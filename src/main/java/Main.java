import java.io.*;
import java.util.*;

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
        String builtIn[] = { "echo", "exit", "type", "pwd" };
        boolean isBuiltIn = checkBuiltIn(builtIn, command);

        if (isBuiltIn) {
            return command + " is a shell builtin";
        } else if (getExecutables(command) != null) {
            return command + " is " + getExecutables(command).getAbsolutePath();
        } else {
            return command + ": not found";
        }
    }

    static void executeCmd(String[] parts) throws Exception {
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

        if (path.equals("~")) {
            dir = new File(System.getenv("HOME"));
        } else if (!dir.isAbsolute()) {
            dir = new File(currentDir, path);
        }

        if (dir.exists() && dir.isDirectory()) {
            currentDir = dir.getAbsoluteFile();
        } else {
            System.out.println("cd: " + path + ": No such file or directory");
        }
    }

    static List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean escaped = false;

        for (char c : input.toCharArray()) {
            if (escaped) {
                current.append(c);
                escaped = false;
                continue;
            }
            if (c == '\\' && !inSingleQuote) {
                escaped = true;
                continue;
            }
            if (c == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote;
            } else if (c == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
            } else if (Character.isWhitespace(c)
                    && !inSingleQuote
                    && !inDoubleQuote) {

                if (current.length() > 0) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            }
            else {
                current.append(c);
            }
        }

        if (current.length() > 0) {
            tokens.add(current.toString());
        }

        return tokens;
    }

    static void echo(String[] parts) {
        String rest = String.join(" ", Arrays.copyOfRange(parts, 1, parts.length));
        boolean gs_present = false;
        int gs_index = -1;
        for (int i = 0; i < parts.length; i++) {
            String s = parts[i];
            if (s.equals(">") || s.equals("1>")) {
                gs_present = true;
                gs_index = i;
                break;
            }
        }
        if (gs_present) {
            String output = String.join(" ", Arrays.copyOfRange(parts, gs_index + 1, parts.length));
            String filename = String.join(" ", Arrays.copyOfRange(parts, 1, gs_index));
            File file = new File(currentDir, filename);
            try {
                FileWriter fw = new FileWriter(file);
                fw.write(output);
                fw.close();
            } catch (IOException e) {

            }
        }
        else {
            System.out.println(rest);
        }

    }

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.print("$ ");

            String input = sc.nextLine();
            String parts[] = tokenize(input).toArray(new String[0]);
            String command = parts[0];
            String rest = String.join(" ",Arrays.copyOfRange(parts, 1, parts.length));
            if (command.toLowerCase().equals("exit")) {
                break;
            } else if (command.toLowerCase().equals("echo")) {
                System.out.println(rest);
            } else if (command.toLowerCase().equals("type")) {
                System.out.println(type(rest));
            } else if (getExecutables(command) != null) {
                executeCmd(parts);
            } else if (command.toLowerCase().equals("pwd")) {
                System.out.println(currentDir.getAbsolutePath());
            } else if (command.toLowerCase().equals("cd")) {
                changeDir(rest);
            } else {
                System.out.println(command + ": command not found");
            }
        }
    }
}
