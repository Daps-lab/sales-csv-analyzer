package com.ivan.analytics;

import com.ivan.analytics.model.SaleItem;
import com.ivan.analytics.parser.OneCReportParser;
import com.ivan.analytics.telegram.TelegramNotifier;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class Main {

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    public static void main(String[] args) throws Exception {
        Path file = args.length > 0 ? Path.of(args[0]) : Path.of("test.xls");
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("Файл звіту не знайдено: " + file.toAbsolutePath());
        }

        OneCReportParser parser = new OneCReportParser();
        OneCReportParser.ParseResult result = parser.parse(file);

        List<SaleItem> items = result.items();

        BigDecimal totalRevenue = items.stream()
                .map(SaleItem::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalQuantity = items.stream()
                .map(SaleItem::quantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<ProductCategory, BigDecimal> revenueByCategory = items.stream()
                .collect(Collectors.groupingBy(
                        item -> ProductCategory.fromProductName(item.productName()),
                        () -> new EnumMap<>(ProductCategory.class),
                        Collectors.reducing(BigDecimal.ZERO, SaleItem::amount, BigDecimal::add)
                ));

        List<SaleItem> topByRevenue = items.stream()
                .sorted(Comparator.comparing(SaleItem::amount).reversed())
                .limit(10)
                .toList();

        String report = buildReport(result, totalRevenue, totalQuantity, revenueByCategory, topByRevenue);
        System.out.println(report);

        TelegramNotifier notifier = new TelegramNotifier();
        if (notifier.isConfigured()) {
            notifier.sendMessage(report);
            System.out.println("Звіт надіслано в Telegram.");
        } else {
            System.out.println("Telegram не налаштовано: задайте змінні середовища TG_BOT_TOKEN і TG_CHAT_ID.");
        }
    }

    private static String buildReport(
            OneCReportParser.ParseResult result,
            BigDecimal totalRevenue,
            BigDecimal totalQuantity,
            Map<ProductCategory, BigDecimal> revenueByCategory,
            List<SaleItem> topByRevenue
    ) {
        StringBuilder report = new StringBuilder();
        report.append("Звіт продажів\n")
                .append("Період: ").append(result.period()).append('\n')
                .append("Позицій у звіті: ").append(result.items().size())
                .append(" (пропущено з помилками: ").append(result.skippedRows()).append(")\n")
                .append("Загальна виручка: ").append(roundWhole(totalRevenue)).append(" грн\n")
                .append("Загальна кількість: ").append(roundWhole(totalQuantity)).append("\n\n")
                .append("--- ТОП-10 товарів за виручкою ---\n");

        for (SaleItem item : topByRevenue) {
            report.append(item.productName()).append(" | ")
                    .append(item.unit()).append(" | кількість ").append(roundWhole(item.quantity()))
                    .append(" | ціна ").append(roundWhole(item.unitPrice()))
                    .append(" | ").append(roundWhole(item.amount())).append(" грн\n");
        }

        report.append("\n--- ПІДСУМОК ЗА КАТЕГОРІЯМИ ---\n");
        BigDecimal totalNetProfit = BigDecimal.ZERO;
        List<CategorySummary> categorySummaries = new ArrayList<>();
        for (ProductCategory category : ProductCategory.values()) {
            BigDecimal revenue = revenueByCategory.getOrDefault(category, BigDecimal.ZERO);
            if (revenue.signum() == 0) {
                continue;
            }
            BigDecimal netProfit = category.netProfit(revenue);
            totalNetProfit = totalNetProfit.add(netProfit);
            categorySummaries.add(new CategorySummary(category, revenue, netProfit));
            report.append(category.label)
                    .append(": виручка ").append(roundWhole(revenue)).append(" грн")
                    .append(", націнка ").append(category.markupPercent).append("%")
                    .append(category.excisePercent.signum() > 0 ? " (акциз " + category.excisePercent + "%)" : "")
                    .append(", орієнтовний чистий прибуток ").append(roundWhole(netProfit)).append(" грн\n");
        }
        report.append("Разом орієнтовний чистий прибуток: ")
                .append(roundWhole(totalNetProfit)).append(" грн\n")
                .append("\n--- ПРІОРИТЕТ ДЛЯ ЗАМОВЛЕННЯ ---\n");

        List<CategorySummary> orderingPriorities = categorySummaries.stream()
                .filter(summary -> summary.netProfit().signum() > 0)
                .sorted(Comparator.comparing(CategorySummary::netProfit).reversed()
                        .thenComparing(CategorySummary::revenue, Comparator.reverseOrder()))
                .limit(5)
                .toList();
        for (int index = 0; index < orderingPriorities.size(); index++) {
            CategorySummary summary = orderingPriorities.get(index);
            report.append(index + 1).append(". ").append(summary.category().label)
                    .append(" — прибуток ").append(roundWhole(summary.netProfit())).append(" грн")
                    .append(", виручка ").append(roundWhole(summary.revenue())).append(" грн\n");
        }

        report.append("Пріоритет показує категорії з найбільшим прибутком за продажами. ")
                .append("Перед замовленням звіряйте його з фактичними залишками та термінами придатності.\n")
                .append("Примітка: прибуток розраховано з націнок; операційні витрати не враховано.");

        return report.toString();
    }

    private static String roundWhole(BigDecimal value) {
        return value.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    private record CategorySummary(ProductCategory category, BigDecimal revenue, BigDecimal netProfit) {}

    private enum ProductCategory {
        CIGARETTES("Сигарети", 5, 5,
                "сигар", "cigarette", "тютюн", "parliament", "camel", "kent", "winston", "marlboro",
                "rothmans", "lucky strike", "chesterfield", "sobranie", "esse", "bond", "l&m", "ld"),
        BREAD("Хліб і випічка", 15, 0,
                "хліб", "батон", "булк", "булоч", "лаваш", "багет", "паляниц", "круасан", "пиріж", "випіч", "плюшка", "слойк", "завит", "бублик", "плетін"),
        DAIRY("Молочні продукти", 20, 0,
                "молоко", "кефір", "йогурт", "сметан", "вершк", "творог", "сир", "масло", "ряжан", "молоч", "моцарел", "бринза"),
        BEER("Пиво", 30, 5,
                "пиво", "beer", "lager", " ale", "оболонь", "львівськ", "чернігівськ", "heineken", "bud", "corona", "hoegaarden", "stella", "carlsberg", "tuborg", "kronenbourg", "leffe"),
        ALCOHOL("Інший алкоголь", 25, 0,
                "горіл", "віскі", "whisky", "віск", "коньяк", "бренді", "ром", "джин", "текіл", "вино", "wine", "шампан", "ігрист", "лікёр", "лікер", "настойк"),
        HOT_DRINKS("Кава та чай", 25, 0,
                "кава", "coffee", "чай", "tea", "jacobs", "nescafe", "tchibo", "cappuccino", "капучино", "американ", "еспрес", "латте", "цикор", "мак кофе"),
        SOFT_DRINKS("Вода та безалкогольні напої", 25, 0,
                "вода", "сік", "напій", "cola", "кола", "pepsi", "пепсі", "fanta", "sprite", "red bull", "non stop", "енергет", "квас", "лимонад", "бон аква", "моршинськ", "миргородськ"),
        GROCERY("Бакалія", 25, 0,
                "круп", "греч", "рис", "макарон", "паста", "спагет", "борош", "цукор", "сіль", "олія", "масло рослин", "соус", "кетчуп", "майонез", "консерв", "тунець", "горош", "кукуруз", "квасол", "спеці", "приправа", "дріждж", "вівсян", "мюслі", "локшин", "лапш", "суп", "ікра кабач"),
        VEGETABLES_AND_FRUIT("Овочі та фрукти", 25, 0,
                "яблук", "банан", "апельсин", "мандарин", "лимон", "груш", "виноград", "полуниц", "ягод", "картоп", "помідор", "томат", "огір", "капуст", "цибул", "часник", "моркв", "буряк", "перець", "зелень", "авокадо", "гриб"),
        MEAT_AND_FISH("М'ясо та риба", 25, 0,
                "м'яс", "мяс", "ковбас", "сосиск", "сардель", "шинка", "бекон", "курк", "куриц", "крило", "спинк", "стегно", "філе", "фарш", "тушка", "котлет", "салям", "риба", "оселед", "лосос", "сьомг", "кревет", "морепродукт", "шпрот"),
        CONFECTIONERY("Солодощі та снеки", 25, 0,
                "цукерк", "цук.", "шоколад", "шок.", "печив", "печ.", "вафл", "пряник", "торт", "тістеч", "зефір", "мармелад", "халв", "чіпс", "сухарик", "горіш", "горіх", "насін", "нас.", "попкорн", "жуваль", "tuc", "lays", "pringles", "chipsters", "cheetos", "хрустим"),
        EGGS("Яйця", 25, 0,
                "яйц"),
        FROZEN("Заморожені продукти", 25, 0,
                "заморож", "пельмен", "вареник", "морозив", "напівфабрикат", "нагетс", "тісто листк"),
        READY_TO_EAT("Готова їжа", 25, 0,
                "салат", "шаурм", "піца", "суші", "рол", "хот-дог", "сендвіч", "бургер", "кулінар", "готова страва"),
        PET_SUPPLIES("Товари для тварин", 25, 0,
                "корм", "whiskas", "kitekat", "friskies", "pedigree", "котяч", "собач"),
        PERSONAL_CARE("Гігієна та догляд", 25, 0,
                "шампун", "мило", "зубн", "паста зуб", "дезодорант", "підгуз", "памперс", "проклад", "бритв", "крем", "ватн"),
        TOBACCO_ACCESSORIES("Супутні тютюнові товари", 25, 0,
                "запальнич", "cricket", "zippo", "сірник", "гільз", "фільтр"),
        HOUSEHOLD("Побутові товари", 25, 0,
                "порошок", "засіб", "серветк", "папір", "туалет", "губк", "пакет", "батарей", "aos", "fairy", "persil", "tide", "domestos", "gala"),
        OTHER("Нерозпізнані товари", 25, 0);

        private final String label;
        private final BigDecimal markupPercent;
        private final BigDecimal excisePercent;
        private final String[] keywords;

        ProductCategory(String label, int markupPercent, int excisePercent, String... keywords) {
            this.label = label;
            this.markupPercent = BigDecimal.valueOf(markupPercent);
            this.excisePercent = BigDecimal.valueOf(excisePercent);
            this.keywords = keywords;
        }

        static ProductCategory fromProductName(String productName) {
            String normalized = productName.toLowerCase(Locale.ROOT);
            for (ProductCategory category : values()) {
                for (String keyword : category.keywords) {
                    if (normalized.contains(keyword)) {
                        return category;
                    }
                }
            }
            return OTHER;
        }

        BigDecimal netProfit(BigDecimal revenue) {
            BigDecimal netMarkupPercent = markupPercent.subtract(excisePercent);
            return revenue.multiply(netMarkupPercent)
                    .divide(ONE_HUNDRED.add(markupPercent), 2, RoundingMode.HALF_UP);
        }
    }
}
