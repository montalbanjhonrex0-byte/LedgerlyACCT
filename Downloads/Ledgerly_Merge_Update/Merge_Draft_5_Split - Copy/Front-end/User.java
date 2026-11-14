import java.io.Serializable;

/** A registered account. Saved to users.dat. */
public class User implements Serializable {
    private static final long serialVersionUID = 1L;
    String name, email, hash, country, code, symbol, currencyName;
    User(String n, String e, String h, String c, CurrencyInfo ci) {
        name=n; email=e; hash=h; country=c; code=ci.code; symbol=ci.symbol; currencyName=ci.name;
    }
}
