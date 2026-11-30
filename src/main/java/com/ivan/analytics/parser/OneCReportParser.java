package com.ivan.analytics.parser;

import com.ivan.analytics.model.SaleItem;
import org.apache.poi.ss.usermodel.*;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OneCReportParser {

    public record ParseResult(String period, List<SaleItem> items, int skippedRows) {}

    public ParseResult parse(Path filePath) throws IOException {
        DataFormatter formatter = new DataFormatter(Locale.US);
        String period = "Не вказано";
        List<SaleItem> items = new ArrayList<>();
        int skippedRows = 0;
        boolean dataStarted = false;

        try (InputStream in = Files.newInputStream(filePath);
             Workbook workbook = WorkbookFactory.create(in)) {

            Sheet sheet = workbook.getSheet("TDSheet");
            if (sheet == null) {
                sheet = workbook.getSheetAt(0);
            }

            for (Row row : sheet) {
                String col1 = cellText(row, 1, formatter);
                String col2 = cellText(row, 2, formatter);
                String col3 = cellText(row, 3, formatter);

                if (col1.startsWith("Период:")) {
                    period = col1.substring("Период:".length()).trim();
                    continue;
                }

                if (!dataStarted) {
                    if (col1.startsWith("Номенклатура")) {
                        dataStarted = true;
                    }
                    continue;
                }

                if (col1.isBlank() || col3.isBlank() || col1.equalsIgnoreCase("Итог")) {
                    continue;
                }

                int lastComma = col1.lastIndexOf(',');
                if (lastComma < 0) {
                    continue;
                }

                String unit = col1.substring(lastComma + 1).trim();
                if (!unit.equals("шт") && !unit.equals("кг")) {
                    continue;
                }

                String rawName = col1.substring(0, lastComma).trim();
                String cleanName = cleanProductName(rawName);

                try {
                    BigDecimal qty = parseDecimal(col2);
                    BigDecimal amount = parseDecimal(col3);
                    items.add(new SaleItem(rawName, cleanName, unit, qty, amount));
                } catch (NumberFormatException ex) {
                    skippedRows++;
                }
            }
        }

        return new ParseResult(period, items, skippedRows);
    }

    private String cellText(Row row, int colIndex, DataFormatter formatter) {
        Cell cell = row.getCell(colIndex);
        if (cell == null) {
            return "";
        }
        return formatter.formatCellValue(cell).trim();
    }

    private BigDecimal parseDecimal(String text) {
        String cleaned = text
                .replace("\u00A0", "")
                .replace(" ", "")
                .trim();

        if (cleaned.contains(".") && cleaned.contains(",")) {
            cleaned = cleaned.replace(",", "");
        } else if (cleaned.contains(",")) {
            cleaned = cleaned.replace(",", ".");
        }

        return new BigDecimal(cleaned);
    }

    private String cleanProductName(String name) {
        String withoutFiscalCode = name.replaceFirst("^[^#\\s]*#\\s*", "");

        return withoutFiscalCode
                .replaceAll(",{2,}", ",")
                .replaceAll("\\s*,\\s*", ", ")
                .replaceAll("\\s{2,}", " ")
                .replaceAll("^,\\s*|\\s*,$", "")
                .trim();
    }
}