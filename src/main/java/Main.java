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

    static void executeCmd(String[] parts, boolean background, int pipe) throws Exception {

        if (pipe != -1) {
            String[] left = Arrays.copyOfRange(parts, 0, pipe);
            String[] right = Arrays.copyOfRange(parts, pipe + 1, parts.length);

            Process p1 = new ProcessBuilder(left).directory(currentDir).start();
            Process p2 = new ProcessBuilder(right).directory(currentDir).start();

            Thread pipeThread = new Thread(() -> {
                try {
                    p1.getInputStream().transferTo(p2.getOutputStream());
                } catch (IOException ignored) {
                } finally {
                    try {
                        p2.getOutputStream().close();
                    } catch (IOException ignored) {
                    }
                }
            });

            Thread outThread = new Thread(() -> {
                try {
                    p2.getInputStream().transferTo(System.out);
                } catch (IOException ignored) {
                }
            });

            Thread errThread = new Thread(() -> {
                try {
                    p2.getErrorStream().transferTo(System.err);
                } catch (IOException ignored) {
                }
            });

            pipeThread.start();
            outThread.start();
            errThread.start();

            p2.waitFor();
            if (p1.isAlive()) {
                p1.destroy();
            }
            pipeThread.join();
            outThread.join();
            errThread.join();
            return;
        }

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

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.print("$ ");

            String input = sc.nextLine();
            String parts[] = tokenize(input).toArray(new String[0]);
            String command = parts[0];
            String rest = String.join(" ", Arrays.copyOfRange(parts, 1, parts.length));
            boolean background = false;
            int pipe = -1;
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i];
                if (part.equals("|")) {
                    pipe = i;
                    break;
                }
            }
            if (parts.length > 0 && parts[parts.length - 1].equals("&")) {
                background = true;
                parts = Arrays.copyOf(parts, parts.length - 1);
            }
            if (command.toLowerCase().equals("exit")) {
                break;
            } else if (command.toLowerCase().equals("echo")) {
                echo(parts);
            } else if (command.toLowerCase().equals("type")) {
                System.out.println(type(rest));
            } else if (getExecutables(command) != null) {
                executeCmd(parts, background, pipe);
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
