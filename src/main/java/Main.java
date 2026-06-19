
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            String inp = sc.nextLine();
            if (inp.trim().isEmpty())
                continue;

            String[] parts = inp.split(" ");
            String command = parts[0];

            if (command.equals("exit")) {
                break;
            } else if (command.equals("echo")) {
                System.out.println(inp.substring(5));
            } else if (command.equals("type")) {
                String target = inp.substring(5).trim();

                if (target.equals("echo") || target.equals("exit") || target.equals("type") || target.equals("pwd")
                        || target.equals("cd")) {
                    System.out.println(target + " is a shell builtin");
                } else {
                    String exePath = getExecutablePath(target);
                    if (exePath != null) {
                        System.out.println(target + " is " + exePath);
                    } else {
                        System.out.println(target + ": not found");
                    }
                }
            } else if (command.equals("pwd")) {
                System.out.println(System.getProperty("user.dir"));
            } else if (command.equals("cd")) {
                String targetDir = inp.substring(3).trim();
                String originalTarget = targetDir;
                if (targetDir.startsWith("~")) {
                    targetDir = targetDir.replaceFirst("~", System.getenv("HOME"));
                }

                Path currentDir = Paths.get(System.getProperty("user.dir"));
                Path resolvedPath = currentDir.resolve(targetDir).normalize();

                if (Files.exists(resolvedPath) && Files.isDirectory(resolvedPath)) {
                    System.setProperty("user.dir", resolvedPath.toAbsolutePath().toString());
                } else {
                    System.out.println("cd: " + originalTarget + ": No such file or directory");
                }
            } else {
                String exePath = getExecutablePath(command);

                if (exePath != null) {
                    try {
                        ProcessBuilder pb = new ProcessBuilder(parts);
                        pb.directory(new java.io.File(System.getProperty("user.dir")));
                        pb.inheritIO();

                        Process process = pb.start();
                        process.waitFor();
                    } catch (IOException | InterruptedException e) {
                        System.out.println("Error executing command: " + e.getMessage());
                    }
                } else {
                    System.out.println(command + ": command not found");
                }
            }
        }
    }

    private static String getExecutablePath(String command) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv != null) {
            String[] directories = pathEnv.split(":");
            for (String dir : directories) {
                Path filePath = Paths.get(dir, command);
                if (Files.isRegularFile(filePath) && Files.isExecutable(filePath)) {
                    return filePath.toString();
                }
            }
        }
        return null;
    }
}
