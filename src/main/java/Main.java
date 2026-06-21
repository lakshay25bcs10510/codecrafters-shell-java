import java.io.*;
import java.util.*;

public class Main {
    static class redirection {
        String commandParts[];
        String outputFile;
        String errorFile;
        String operator;
    }

    static class Job {
        int jobId;
        long pid;
        String command;
        String status;

        Job(int jobId, long pid, String command, String status) {
            this.jobId = jobId;
            this.pid = pid;
            this.command = command;
            this.status = status;
        }
    }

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
        String builtIn[] = { "echo", "exit", "type", "pwd", "jobs" };
        boolean isBuiltIn = checkBuiltIn(builtIn, command);

        if (isBuiltIn) {
            return command + " is a shell builtin";
        } else if (getExecutables(command) != null) {
            return command + " is " + getExecutables(command).getAbsolutePath();
        } else {
            return command + ": not found";
        }
    }

    static int getNextJobId() {
        int id = 1;
        while (true) {
            boolean used = false;
            for (Job job : jobs) {
                if (job.jobId == id) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                return id;
            }
            id++;
        }
    };

    static List<Job> jobs = new ArrayList<>();

    static void executeCmd(String[] parts, boolean background) throws Exception {

        redirection r = parseRedirection(parts);

        ProcessBuilder pb = new ProcessBuilder(r.commandParts);
        pb.directory(currentDir);
        Process process = pb.start();

        if (background) {
            int jobId = getNextJobId();
            long pid = process.pid();

            System.out.println("[" + jobId + "] " + pid);
            Job job = new Job(jobId, pid, String.join(" ", r.commandParts), "Running");
            jobs.add(job);
            new Thread(() -> {
                try {
                    process.getInputStream().transferTo(System.out);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }).start();

            new Thread(() -> {
                try {
                    process.getErrorStream().transferTo(System.err);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }).start();

            new Thread(() -> {
                try {
                    process.waitFor();
                    job.status = "Done";

                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }).start();

            return;
        }

        if (r.outputFile != null) {
            if (r.outputFile != null) {
                if (r.operator.equals(">") || r.operator.equals("1>")) {
                    FileOutputStream fos = new FileOutputStream(r.outputFile);
                    process.getInputStream().transferTo(fos);
                    fos.close();
                } else if (r.operator.equals(">>") || r.operator.equals("1>>")) {
                    FileOutputStream fos = new FileOutputStream(r.outputFile, true);
                    process.getInputStream().transferTo(fos);
                    fos.close();
                }
            }
        } else {
            process.getInputStream().transferTo(System.out);
        }

        if (r.errorFile != null) {
            if (r.operator.equals("2>")) {
                FileOutputStream fos = new FileOutputStream(r.errorFile);
                process.getErrorStream().transferTo(fos);
                fos.close();
            } else if (r.operator.equals("2>>")) {
                FileOutputStream fos = new FileOutputStream(r.errorFile, true);
                process.getErrorStream().transferTo(fos);
                fos.close();
            }
        } else {
            process.getErrorStream().transferTo(System.err);
        }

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
            } else {
                current.append(c);
            }
        }

        if (current.length() > 0) {
            tokens.add(current.toString());
        }

        return tokens;
    }

    static redirection parseRedirection(String[] parts) {
        redirection r = new redirection();
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].equals(">") || parts[i].equals("1>")) {
                r.commandParts = Arrays.copyOfRange(parts, 0, i);
                r.outputFile = parts[i + 1];
                r.operator = parts[i];
                return r;
            } else if (parts[i].equals("2>")) {
                r.commandParts = Arrays.copyOfRange(parts, 0, i);
                r.errorFile = parts[i + 1];
                r.operator = parts[i];
                return r;
            } else if (parts[i].equals(">>") || parts[i].equals("1>>")) {
                r.commandParts = Arrays.copyOfRange(parts, 0, i);
                r.outputFile = parts[i + 1];
                r.operator = parts[i];
                return r;
            } else if (parts[i].equals("2>>")) {
                r.commandParts = Arrays.copyOfRange(parts, 0, i);
                r.errorFile = parts[i + 1];
                r.operator = parts[i];
                return r;
            }
        }
        r.commandParts = parts;
        r.outputFile = null;
        r.errorFile = null;
        return r;
    }

    static void echo(String[] parts) throws IOException {
        redirection r = parseRedirection(parts);
        String output = String.join(" ", Arrays.copyOfRange(r.commandParts, 1, r.commandParts.length));
        if (r.outputFile != null) {
            if (r.operator.equals(">") || r.operator.equals("1>")) {
                try {
                    File file = new File(r.outputFile);
                    FileWriter fw = new FileWriter(file);
                    fw.write(output + "\n");
                    fw.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            } else if (r.operator.equals(">>") || r.operator.equals("1>>")) {
                try {
                    File file = new File(r.outputFile);
                    FileWriter fw = new FileWriter(file, true);
                    fw.write(output + "\n");
                    fw.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        } else if (r.errorFile != null) {
            new File(r.errorFile).createNewFile();
            System.err.println(output);
        } else {
            System.out.println(output);
        }
    }

    static void jobs(String[] parts) {
        for (int i = 0; i < jobs.size(); i++) {
            Job job = jobs.get(i);
            if (i == jobs.size() - 1) {
                System.out.println("[" + job.jobId + "]+  " + job.status + "                 " + job.command);
            } else if (i == jobs.size() - 2) {
                System.out.println("[" + job.jobId + "]-  " + job.status + "                 " + job.command);
            } else {
                System.out.println("[" + job.jobId + "]   " + job.status + "                 " + job.command);
            }
        }
        for (int i = jobs.size() - 1; i >= 0; i--) {
            Job job = jobs.get(i);
            if (job.status.equals("Done")) {
                jobs.remove(i);
            }
        }
    }

    static void reapJobs() {
        for (int i = 0; i < jobs.size(); i++) {
            Job job = jobs.get(i);
            if (job.status.equals("Done")) {
                if (i == jobs.size() - 1) {
                    System.out.println("[" + job.jobId + "]+  " + job.status + "                 " + job.command);
                } else if (i == jobs.size() - 2) {
                    System.out.println("[" + job.jobId + "]-  " + job.status + "                 " + job.command);
                } else {
                    System.out.println("[" + job.jobId + "]   " + job.status + "                 " + job.command);
                }
            }
        }
        for (int i = jobs.size() - 1; i >= 0; i--) {
            Job job = jobs.get(i);
            if (job.status.equals("Done")) {
                jobs.remove(i);
            }
        }
    }

    static List<String[]> parsePipeline(String parts[]) {
        List<String[]> commands = new ArrayList<>();
        int start = 0;
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].equals("|")) {
                commands.add(Arrays.copyOfRange(parts, start, i));
                start = i + 1;
            }
        }
        commands.add(Arrays.copyOfRange(parts, start, parts.length));
        return commands;
    }

    static boolean isBuiltin(String cmd) {
        return cmd.equals("echo")
                || cmd.equals("pwd")
                || cmd.equals("type");
    }

    static String runBuiltin(String[] parts) {

        String cmd = parts[0];

        if (cmd.equals("echo")) {
            return String.join(" ",
                    Arrays.copyOfRange(parts, 1, parts.length))
                    + "\n";
        }

        if (cmd.equals("pwd")) {
            return currentDir.getAbsolutePath() + "\n";
        }

        if (cmd.equals("type")) {
            String arg = parts.length > 1 ? parts[1] : "";
            return type(arg) + "\n";
        }

        return "";
    }

    static boolean pipelineContainsBuiltin(List<String[]> commands) {
        for (String[] cmd : commands) {
            if (isBuiltin(cmd[0])) {
                return true;
            }
        }
        return false;
    }

    static void executePipeline(String[] parts) throws Exception {

        List<String[]> commands = parsePipeline(parts);

        if (!pipelineContainsBuiltin(commands)) {

            List<ProcessBuilder> builders = new ArrayList<>();

            for (String[] cmd : commands) {
                ProcessBuilder pb = new ProcessBuilder(cmd);
                pb.directory(currentDir);
                builders.add(pb);
            }

            List<Process> processes = ProcessBuilder.startPipeline(builders);

            Process last = processes.get(processes.size() - 1);

            last.getInputStream().transferTo(System.out);
            last.getErrorStream().transferTo(System.err);

            last.waitFor();
        } else {
            byte[] currentInput = null;

            for (String[] cmd : commands) {

                String name = cmd[0];

                ByteArrayOutputStream output = new ByteArrayOutputStream();

                if (isBuiltin(name)) {

                    String result = runBuiltin(cmd);

                    output.write(result.getBytes());
                } else {

                    ProcessBuilder pb = new ProcessBuilder(cmd);

                    pb.directory(currentDir);

                    Process process = pb.start();

                    if (currentInput != null) {

                        OutputStream stdin = process.getOutputStream();

                        stdin.write(currentInput);
                        stdin.close();
                    }

                    process.getInputStream()
                            .transferTo(output);

                    process.waitFor();
                }

                currentInput = output.toByteArray();
            }

            System.out.write(currentInput);
        }
    }

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.print("$ ");

            String input = sc.nextLine();
            String parts[] = tokenize(input).toArray(new String[0]);
            String command = parts[0];
            String rest = String.join(" ", Arrays.copyOfRange(parts, 1, parts.length));
            boolean background = false;
            boolean pipe = false;
            for (String part : parts) {
                if (part.equals("|")) {
                    pipe = true;
                    break;
                }
            }
            if (parts.length > 0 && parts[parts.length - 1].equals("&")) {
                background = true;
                parts = Arrays.copyOf(parts, parts.length - 1);
            }
            if (pipe) {
                executePipeline(parts);
                reapJobs();
                continue;
            }
            if (command.toLowerCase().equals("exit")) {
                break;
            } else if (command.toLowerCase().equals("echo")) {
                echo(parts);
            } else if (command.toLowerCase().equals("type")) {
                System.out.println(type(rest));
            } else if (getExecutables(command) != null) {
                executeCmd(parts, background);
            } else if (command.toLowerCase().equals("pwd")) {
                System.out.println(currentDir.getAbsolutePath());
            } else if (command.toLowerCase().equals("cd")) {
                changeDir(rest);
            } else if (command.toLowerCase().equals("jobs")) {
                jobs(parts);
                continue;
            } else {
                System.out.println(command + ": command not found");
            }

            reapJobs();
        }
    }
}
