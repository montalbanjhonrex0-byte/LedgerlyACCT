import java.io.Serializable;

public class CurrencyInfo implements Serializable {
    private static final long serialVersionUID = 1L;
    String code, symbol, name;
    CurrencyInfo(String code, String symbol, String name) {
        this.code = code; this.symbol = symbol; this.name = name;
    }
    public String toString() {
        return code + " (" + symbol + ") — " + name;
    }
}
