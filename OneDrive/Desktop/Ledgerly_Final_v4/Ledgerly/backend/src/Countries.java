import java.util.LinkedHashMap;

class Countries {
    static LinkedHashMap<String, CurrencyInfo> all() {
        LinkedHashMap<String, CurrencyInfo> countries = new LinkedHashMap<>();
        countries.put("Philippines", new CurrencyInfo("PHP", "₱", "Philippine Peso"));
        countries.put("United States", new CurrencyInfo("USD", "$", "US Dollar"));
        countries.put("Canada", new CurrencyInfo("CAD", "$", "Canadian Dollar"));
        countries.put("United Kingdom", new CurrencyInfo("GBP", "£", "British Pound"));
        countries.put("Australia", new CurrencyInfo("AUD", "$", "Australian Dollar"));
        countries.put("Singapore", new CurrencyInfo("SGD", "$", "Singapore Dollar"));
        countries.put("India", new CurrencyInfo("INR", "₹", "Indian Rupee"));
        countries.put("Japan", new CurrencyInfo("JPY", "¥", "Japanese Yen"));
        countries.put("Indonesia", new CurrencyInfo("IDR", "Rp", "Indonesian Rupiah"));
        countries.put("Malaysia", new CurrencyInfo("MYR", "RM", "Malaysian Ringgit"));
        countries.put("United Arab Emirates", new CurrencyInfo("AED", "د.إ", "UAE Dirham"));
        return countries;
    }
}
