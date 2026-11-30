Sales CSV Analyzer & Telegram Reporting

[Deutsch](#deutsch) · [English](#english)

## English

Java application for analyzing 1C sales reports in `.xls` format and sending a compact report to Telegram.

### Features

- Parses 1C Excel sales reports.
- Calculates total revenue, total quantity, and the top 10 products by revenue.
- Categorizes products into tobacco, bakery, dairy, beer, beverages, groceries, fruit and vegetables, meat and fish, snacks, household goods, and more.
- Estimates profit by category using configured markups and excise tax assumptions.
- Shows the most profitable categories as an ordering priority.
- Sends the completed report through a Telegram bot.

### Technologies

- Java 25
- Maven
- Apache POI
- Jackson
- Telegram Bot API

### Run in IntelliJ IDEA

1. Open the project folder in IntelliJ IDEA.
2. Configure Java 25 as the project SDK.
3. Open `src/main/java/com/ivan/analytics/Main.java`.
4. Run the `main` method.
5. Optionally, pass the path to another `.xls` report as the first program argument.

By default, the application reads `test.xls` from the project root.

### Telegram configuration

Add these environment variables to the Run Configuration in IntelliJ IDEA:

```text
TG_BOT_TOKEN=your_bot_token
TG_CHAT_ID=your_chat_id
```

The application prints the report to the console when Telegram is not configured.

> Never commit bot tokens, chat IDs, API keys, or private sales reports. The `.idea/` directory is ignored to prevent local IntelliJ settings from being published.

### Profit assumptions

The current estimate uses the following markup rules:

| Category | Markup | Excise tax |
| --- | ---: | ---: |
| Cigarettes | 5% | 5% |
| Bread and bakery | 15% | 0% |
| Dairy products | 20% | 0% |
| Beer | 30% | 5% |
| Other categories | 25% | 0% |

The profit figure is an estimate based on revenue and markup rules. Operating costs, returns, discounts, and stock balances are not included.

---

## Deutsch

Java-Anwendung zur Analyse von 1C-Verkaufsberichten im `.xls`-Format und zum Versand eines kompakten Berichts an Telegram.

### Funktionen

- Liest Excel-Verkaufsberichte aus 1C ein.
- Berechnet Gesamtumsatz, Gesamtmenge und die zehn umsatzstärksten Produkte.
- Kategorisiert Produkte, zum Beispiel Tabakwaren, Backwaren, Milchprodukte, Bier, Getränke, Lebensmittel, Obst und Gemüse, Fleisch und Fisch, Snacks und Haushaltswaren.
- Schätzt den Gewinn je Kategorie anhand definierter Aufschläge und Verbrauchsteuer-Annahmen.
- Zeigt die profitabelsten Kategorien als Bestellpriorität an.
- Sendet den fertigen Bericht über einen Telegram-Bot.

### Technologien

- Java 25
- Maven
- Apache POI
- Jackson
- Telegram Bot API

### Starten in IntelliJ IDEA

1. Öffnen Sie den Projektordner in IntelliJ IDEA.
2. Wählen Sie Java 25 als Projekt-SDK.
3. Öffnen Sie `src/main/java/com/ivan/analytics/Main.java`.
4. Starten Sie die Methode `main`.
5. Optional kann der Pfad zu einem anderen `.xls`-Bericht als erstes Programmargument übergeben werden.

Standardmäßig liest die Anwendung `test.xls` aus dem Projektstamm.

### Telegram konfigurieren

Fügen Sie in IntelliJ IDEA in der Run Configuration diese Umgebungsvariablen hinzu:

```text
TG_BOT_TOKEN=your_bot_token
TG_CHAT_ID=your_chat_id
```

Wenn Telegram nicht konfiguriert ist, wird der Bericht in der Konsole ausgegeben.

> Bot-Tokens, Chat-IDs, API-Schlüssel und vertrauliche Verkaufsberichte dürfen niemals in das Repository übernommen werden. Das Verzeichnis `.idea/` wird ignoriert, damit lokale IntelliJ-Einstellungen nicht veröffentlicht werden.

### Annahmen zur Gewinnschätzung

| Kategorie | Aufschlag | Verbrauchsteuer |
| --- | ---: | ---: |
| Zigaretten | 5 % | 5 % |
| Brot und Backwaren | 15 % | 0 % |
| Milchprodukte | 20 % | 0 % |
| Bier | 30 % | 5 % |
| Andere Kategorien | 25 % | 0 % |

Der Gewinn ist eine Schätzung auf Grundlage des Umsatzes und der Aufschlagsregeln. Betriebskosten, Retouren, Rabatte und Lagerbestände sind nicht enthalten.
