import java.io.File;
import java.util.Scanner;

public class Main {
    static boolean checkBuiltIn(String arr[], String command) {
        for (String s : arr) {
            if (s.equals(command)) {
                return true;
            }
        }
        return false;

    }

    static boolean checkExecutables(String command) {
        // Implementation for checking executables in PATH
        String path = System.getenv("PATH");
        String[] directories = path.split(File.pathSeparator);
        for (String dir : directories) {
            File file = new File(dir, command);
            if (file.exists() && file.canExecute()) {
                file1 = file;
                return true;
            }
        }
        return false;
    }

    static File file1;

    static String type(String command) {
        // Implementation for type command
        String builtIn[] = { "echo", "exit", "type" };
        boolean isBuiltIn = checkBuiltIn(builtIn, command);

        if (isBuiltIn) {
            return command + " is a shell builtin";
        } else if (checkExecutables(command)) {
            return command + " is " + file1.getAbsolutePath();
        } else {
            return command + ": not found";
        }
    }

    static void executeCmd(String []parts) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(parts);
        pb.command().set(0, file1.getAbsolutePath());

        Process process = pb.start();

        process.getInputStream().transferTo(System.out);
        process.getErrorStream().transferTo(System.err);

        process.waitFor();
        
    }

    public static void main(String[] args) throws Exception {
        while (true) {
            System.out.print("$ ");

            Scanner sc = new Scanner(System.in);
            String input = sc.nextLine();
            String parts[] = input.split(" ");
            String command = parts[0];
            String rest = parts.length > 1 ? input.substring(command.length()).trim() : "";
            if (command.toLowerCase().equals("exit")) {
                break;
            } else if (command.toLowerCase().equals("echo")) {
                System.out.println(rest);
            } else if (command.toLowerCase().equals("type")) {
                System.out.println(type(command));
            } else if (checkExecutables(input)) {
                executeCmd(parts);
            } else {
                System.out.println(command + ": command not found");
            }
        }
    }
}
