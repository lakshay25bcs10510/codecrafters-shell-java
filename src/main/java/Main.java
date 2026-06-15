import java.util.Scanner;

public class Main {
    static boolean check(String arr[], String command) {
        for (String s : arr) {
            if (s.equals(command)) {
                return true;
            }
        }
        return false;

    }
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
        String builtIn[] = {"echo", "exit", "type"};
        while (true) {
            System.out.print("$ ");

            Scanner sc = new Scanner(System.in);
            String command = sc.nextLine();
            if (command.toLowerCase().equals("exit")) {
                break;
            }
            else if (command.toLowerCase().startsWith("echo ")) {
                System.out.println(command.substring(5));
            }
            else if (command.toLowerCase().startsWith("type ")) {
                String typeCommand = command.substring(5);
                boolean isBuiltIn = check(builtIn, typeCommand);
                if (isBuiltIn) {
                    System.out.println(typeCommand + " is a shell builtin");
                } else {
                    System.out.println(typeCommand + ": not found");
                }
            }
            else {
                System.out.println(command + ": command not found");
            }
        }
    }
}
