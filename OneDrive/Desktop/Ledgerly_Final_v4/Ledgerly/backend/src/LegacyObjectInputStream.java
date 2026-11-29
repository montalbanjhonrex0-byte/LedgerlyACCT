import java.io.*;

class LegacyObjectInputStream extends ObjectInputStream {
    LegacyObjectInputStream(InputStream in) throws IOException { super(in); }

    @Override protected ObjectStreamClass readClassDescriptor() throws IOException, ClassNotFoundException {
        ObjectStreamClass d = super.readClassDescriptor();
        String now;
        switch (d.getName()) {
            case "LedgerlyAccounting$User": now = "User"; break;
            case "LedgerlyAccounting$CurrencyInfo": now = "CurrencyInfo"; break;
            case "LedgerlyAccounting$Entry": now = "BookEntry"; break;
            case "LedgerlyAccounting$TransactionBook": now = "TransactionBook"; break;
            default: return d;
        }
        return ObjectStreamClass.lookup(Class.forName(now));
    }
}
