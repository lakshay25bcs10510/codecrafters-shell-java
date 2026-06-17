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

    static File getExecutables(String command) {
        // Implementation for checking executables in PATH
        String path = System.getenv("PATH");
        String[] directories = path.split(File.pathSeparator);
        for (String dir : directories) {
            File file = new File(dir, command);
            if (file.exists() && file.canExecute()) {
                return file;
            }
        }
        return null;
    }

    static String type(String command) {
        // Implementation for type command
        String builtIn[] = { "echo", "exit", "type", "pwd"};
        boolean isBuiltIn = checkBuiltIn(builtIn, command);

        if (isBuiltIn) {
            return command + " is a shell builtin";
        } else if (getExecutables(command) != null) {
            return command + " is " + getExecutables(command).getAbsolutePath();
        } else {
            return command + ": not found";
        }
    }

    static void executeCmd(String []parts) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(parts);
        pb.directory(currentDir);
        Process process = pb.start();

        process.getInputStream().transferTo(System.out);
        process.getErrorStream().transferTo(System.err);

        process.waitFor();
        
    }

    static File currentDir = new File(System.getProperty("user.dir"));

    static void changeDir(String path) {
        File dir = new File(path);

        if (!dir.isAbsolute()) {
            dir = new File(currentDir, path);
        }
        if (dir.exists() && dir.isDirectory()) {
            currentDir = dir.getAbsoluteFile();
        }
        else if (path.equals("~")) {
            currentDir = new File(System.getProperty("user.home"));
            path = System.getenv("HOME");
        }
        else {
            System.out.println("cd: " + path + ": No such file or directory");
        }
    }

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.print("$ ");

            String input = sc.nextLine();
            String parts[] = input.trim().split("\\s+");
            String command = parts[0];
            String rest = parts.length > 1 ? input.substring(command.length()).trim() : "";
            if (command.toLowerCase().equals("exit")) {
                break;
            }
            else if (command.toLowerCase().equals("echo")) {
                System.out.println(rest);
            }
            else if (command.toLowerCase().equals("type")) {
                System.out.println(type(rest));
            }
            else if (getExecutables(command) != null) {
                executeCmd(parts);
            }
            else if(command.toLowerCase().equals("pwd")) {
                System.out.println(currentDir.getAbsolutePath());
            }
            else if (command.toLowerCase().equals("cd")) {
                changeDir(rest);
            }
            else {
                System.out.println(command + ": command not found");
            }
        }
    }
}
