
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        // TODO: Uncomment the code below to pass the first stage

        while (true) {
            System.out.print("$ ");
            String inp = sc.nextLine();

            if (inp.equals("exit")) {
                break;
            } else if (inp.startsWith("echo ")) {
                System.out.println(inp.substring(5));
            } else if (inp.startsWith("type ")) {
                String targetCommand = inp.substring(5).trim();

                if (targetCommand.equals("echo") || targetCommand.equals("exit") || targetCommand.equals("type")) {
                    System.out.println(targetCommand + " is a shell builtin");
                } else {
                    String pathEnv = System.getenv("PATH");
                    boolean found = false;

                    if (pathEnv != null) {
                        String[] directories = pathEnv.split(":");

                        for (String dir : directories) {
                            Path filePath = Paths.get(dir, targetCommand);

                            if (Files.isRegularFile(filePath) && Files.isExecutable(filePath)) {
                                System.out.println(targetCommand + " is " + filePath.toString());
                                found = true;
                                break;
                            }
                        }
                    }

                    if (!found) {
                        System.out.println(targetCommand + ": not found");
                    }
                }
            } else {
                System.out.println(inp + ": command not found");
            }

        }

    }
}
