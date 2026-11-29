import java.util.Map;

interface StoreContext {
    User currentUser();
    Map<String, User> users();
    void replaceUsers(Map<String, User> users);
}
