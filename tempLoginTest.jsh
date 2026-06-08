import dao.UserDAO;
import model.User;
UserDAO dao = new UserDAO();
User user = dao.authenticate("admin", "admin123");
if (user == null) {
    System.out.println("AUTH FAIL");
} else {
    System.out.println("AUTH PASS: " + user.getUsername());
}
