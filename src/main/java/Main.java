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
        String typeCommand = command.substring(5);
        boolean isBuiltIn = checkBuiltIn(builtIn, typeCommand);

        if (isBuiltIn) {
            return typeCommand + " is a shell builtin";
        } else if (checkExecutables(typeCommand)) {
            return typeCommand + " is " + file1.getAbsolutePath();
        } else {
            return typeCommand + ": not found";
        }
    }

    static void executeCmd(String command) {
        ProcessBuilder pb = new ProcessBuilder(file1.getAbsolutePath());
        Process process = pb.start();
        int exitCode = process.waitFor();
        System.out.println(exitCode);
    }

    public static void main(String[] args) throws Exception {
        while (true) {
            System.out.print("$ ");

            Scanner sc = new Scanner(System.in);
            String command = sc.nextLine();
            if (command.toLowerCase().equals("exit")) {
                break;
            } else if (command.toLowerCase().startsWith("echo ")) {
                System.out.println(command.substring(5));
            } else if (command.toLowerCase().startsWith("type ")) {
                System.out.println(type(command));
            } else if (checkExecutables(command)) {
                executeCmd(command);
            } else {
                System.out.println(command + ": command not found");
            }
        }
    }
}
