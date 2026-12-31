public class Probe {
 public static void main(String[] args) {
  System.out.println("OK " + System.getenv("GAME_USERNAME") + " " + System.getenv("GAME_LANGUAGE") + " " + String.join(" ",args));
 }
}
