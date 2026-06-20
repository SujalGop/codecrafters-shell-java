import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;

public class Main {
    static String currentDirectory = System.getProperty("user.dir");
    static java.util.List<Job> backgroundJobs = new java.util.ArrayList<>();

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        while (true) {
            int currentTotalJobs = backgroundJobs.size();
            java.util.List<Job> jobsToReap = new java.util.ArrayList<>();
            
            for (int i = 0; i < currentTotalJobs; i++) {
                Job job = backgroundJobs.get(i);
                
                if (!isJobRunning(job.process)) {
                    char marker = ' '; 
                    if (i == currentTotalJobs - 1) {
                        marker = '+'; 
                    } else if (i == currentTotalJobs - 2) {
                        marker = '-'; 
                    }
                    
                    String cleanCommand = job.command;
                    if (cleanCommand.endsWith(" &")) {
                        cleanCommand = cleanCommand.substring(0, cleanCommand.length() - 2);
                    } else if (cleanCommand.endsWith("&")) {
                        cleanCommand = cleanCommand.substring(0, cleanCommand.length() - 1);
                    }
                    
                    System.out.printf("[%d]%c  %-24s%s\n", job.id, marker, "Done", cleanCommand);
                    jobsToReap.add(job);
                }
            }
            backgroundJobs.removeAll(jobsToReap);
            
            System.out.print("$ ");
            if (!sc.hasNextLine()) break;
            String inp = sc.nextLine();
            if (inp.trim().isEmpty()) continue;

            java.util.List<String> parsedArgs = parseArguments(inp);
            if (parsedArgs.isEmpty()) continue;

            boolean runInBackground = false;
            if (parsedArgs.get(parsedArgs.size() - 1).equals("&")) {
                runInBackground = true;
                parsedArgs.remove(parsedArgs.size() - 1);
            }
            if (parsedArgs.isEmpty()) continue;

            String outputFile = null;
            String errorFile = null;
            boolean appendOutput = false; 
            boolean appendError = false; 
            
            for (int i = 0; i < parsedArgs.size() - 1; ) {
                String arg = parsedArgs.get(i);
                if (arg.equals(">") || arg.equals("1>")) {
                    outputFile = parsedArgs.get(i + 1);
                    appendOutput = false;
                    parsedArgs.remove(i + 1);
                    parsedArgs.remove(i);
                } else if (arg.equals(">>") || arg.equals("1>>")) {
                    outputFile = parsedArgs.get(i + 1);
                    appendOutput = true;
                    parsedArgs.remove(i + 1);
                    parsedArgs.remove(i);
                } else if (arg.equals("2>")) {
                    errorFile = parsedArgs.get(i + 1);
                    appendError = false; 
                    parsedArgs.remove(i + 1);
                    parsedArgs.remove(i);
                } else if (arg.equals("2>>")) {
                    errorFile = parsedArgs.get(i + 1);
                    appendError = true;
                    parsedArgs.remove(i + 1);
                    parsedArgs.remove(i);
                } else {
                    i++; 
                }
            }

            String command = parsedArgs.get(0);

            java.io.PrintStream out = System.out; 
            if (outputFile != null) {
                java.io.File file = new java.io.File(outputFile);
                if (file.getParentFile() != null) file.getParentFile().mkdirs(); 
                out = new java.io.PrintStream(new java.io.FileOutputStream(file, appendOutput));
            }
            
            java.io.PrintStream err = System.out; 
            if (errorFile != null) {
                java.io.File file = new java.io.File(errorFile);
                if (file.getParentFile() != null) file.getParentFile().mkdirs(); 
                err = new java.io.PrintStream(new java.io.FileOutputStream(file, appendError));
            }

            //if (parsedArgs.contains("|")) {
                java.util.List<java.util.List<String>> pipelineStages = new java.util.ArrayList<>();
                java.util.List<String> currentStage = new java.util.ArrayList<>();
                for (String arg : parsedArgs) {
                    if (arg.equals("|")) {
                        pipelineStages.add(currentStage);
                        currentStage = new java.util.ArrayList<>();
                    } else {
                        currentStage.add(arg);
                    }
                }
                pipelineStages.add(currentStage);

                boolean allExternal = true;
                for (java.util.List<String> stage : pipelineStages) {
                    if (isBuiltin(stage.get(0))) {
                        allExternal = false;
                        break;
                    }
                }

                if (allExternal) {
                    java.util.List<ProcessBuilder> builders = new java.util.ArrayList<>();
                    boolean valid = true;

                    for (int j = 0; j < pipelineStages.size(); j++) {
                        java.util.List<String> stage = pipelineStages.get(j);
                        String cmd = stage.get(0);
                        String exePath = getExecutablePath(cmd);

                        if (exePath == null) {
                            err.println(cmd + ": command not found");
                            valid = false;
                            break;
                        }
                        
                        stage.set(0, exePath);
                        ProcessBuilder pb = new ProcessBuilder(stage);
                        pb.directory(new java.io.File(currentDirectory));
                        pb.redirectError(ProcessBuilder.Redirect.INHERIT);

                        if (j == 0) {
                            pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
                        }

                        if (j == pipelineStages.size() - 1) {
                            if (outputFile != null) {
                                if (appendOutput) pb.redirectOutput(ProcessBuilder.Redirect.appendTo(new java.io.File(outputFile)));
                                else pb.redirectOutput(new java.io.File(outputFile));
                            } else {
                                pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                            }

                            if (errorFile != null) {
                                if (appendError) pb.redirectError(ProcessBuilder.Redirect.appendTo(new java.io.File(errorFile)));
                                else pb.redirectError(new java.io.File(errorFile));
                            }
                        }
                        builders.add(pb);
                    }

                    if (valid) {
                        try {
                            java.util.List<Process> processes = ProcessBuilder.startPipeline(builders);
                            Process lastProcess = processes.get(processes.size() - 1);

                            if (runInBackground) {
                                int nextJobId = 1;
                                if (!backgroundJobs.isEmpty()) {
                                    int maxId = 0;
                                    for (Job jb : backgroundJobs) {
                                        if (jb.id > maxId) maxId = jb.id;
                                    }
                                    nextJobId = maxId + 1;
                                }
                                System.out.println("[" + nextJobId + "] " + lastProcess.pid());
                                backgroundJobs.add(new Job(nextJobId, lastProcess.pid(), inp.trim(), lastProcess));
                            } else {
                                lastProcess.waitFor();
                            }
                        } catch (Exception e) {
                            err.println("Pipeline error: " + e.getMessage());
                        }
                    }
                } else {
                    byte[] currentInputData = new byte[0];
                    
                    for (int j = 0; j < pipelineStages.size(); j++) {
                        java.util.List<String> stage = pipelineStages.get(j);
                        String cmd = stage.get(0);
                        boolean isLast = (j == pipelineStages.size() - 1);

                        java.io.ByteArrayOutputStream stageOutput = new java.io.ByteArrayOutputStream();
                        java.io.PrintStream stageOutStream = isLast ? out : new java.io.PrintStream(stageOutput);
                        java.io.ByteArrayInputStream stageInputStream = new java.io.ByteArrayInputStream(currentInputData);

                        try {
                            if (isBuiltin(cmd)) {
                                executeBuiltin(stage, stageOutStream, err);
                            } else {
                                String exe = getExecutablePath(cmd);
                                if (exe != null) {
                                    stage.set(0, exe);
                                    ProcessBuilder pb = new ProcessBuilder(stage).directory(new java.io.File(currentDirectory));
                                    pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                                    Process p = pb.start();

                                    if (currentInputData.length > 0) {
                                        stageInputStream.transferTo(p.getOutputStream());
                                    }
                                    p.getOutputStream().close(); 

                                    p.getInputStream().transferTo(stageOutStream);
                                    p.waitFor();
                                } else {
                                    err.println(cmd + ": command not found");
                                    break;
                                }
                            }
                        } catch (Exception e) {
                            err.println("Pipeline error: " + e.getMessage());
                            break;
                        }

                        if (!isLast) {
                            currentInputData = stageOutput.toByteArray();
                        }
                    }
                }
            }
            else if (isBuiltin(command)) {
                executeBuiltin(parsedArgs, out, err);
            } 
            else {
                String exePath = getExecutablePath(command);
                if (exePath != null) {
                    try {
                        ProcessBuilder pb = new ProcessBuilder(parsedArgs);
                        pb.directory(new java.io.File(currentDirectory));
                        
                        pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
                        
                        if (outputFile != null) {
                            if (appendOutput) {
                                pb.redirectOutput(ProcessBuilder.Redirect.appendTo(new java.io.File(outputFile)));
                            } else {
                                pb.redirectOutput(new java.io.File(outputFile));
                            }
                        } else {
                            pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                        }
                        
                        if (errorFile != null) {
                            if (appendError) {
                                pb.redirectError(ProcessBuilder.Redirect.appendTo(new java.io.File(errorFile)));
                            } else {
                                pb.redirectError(new java.io.File(errorFile));
                            }
                        } else {
                            pb.redirectError(ProcessBuilder.Redirect.INHERIT); 
                        }
                        
                        Process process = pb.start();
                        
                        if (runInBackground) {
                            int nextJobId = 1;
                            if (!backgroundJobs.isEmpty()) {
                                int maxId = 0;
                                for (Job j : backgroundJobs) {
                                    if (j.id > maxId) maxId = j.id;
                                }
                                nextJobId = maxId + 1;
                            }
                            System.out.println("[" + nextJobId + "] " + process.pid());
                            backgroundJobs.add(new Job(nextJobId, process.pid(), inp.trim(), process));
                        }  
                        else {
                            process.waitFor(); 
                        }
                    } catch (java.io.IOException | InterruptedException e) {
                        err.println("Error executing command: " + e.getMessage());
                    }
                } else {
                    err.println(command + ": command not found");
                }
            }

            if (out != System.out) out.close();
            if (err != System.out) err.close();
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

    private static java.util.List<String> parseArguments(String input) {
        java.util.List<String> args = new java.util.ArrayList<>();
        StringBuilder currentArg = new StringBuilder();
        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;
        boolean escapeNext = false;
        boolean inWord = false; 

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (escapeNext) {
                currentArg.append(c);
                escapeNext = false;
                inWord = true;
            } 
            else if (c == '\\' && !inSingleQuotes) {
                if (inDoubleQuotes) {
                    if (i + 1 < input.length()) {
                        char nextC = input.charAt(i + 1);
                        if (nextC == '\\' || nextC == '"' || nextC == '$' || nextC == '\n') {
                            escapeNext = true; 
                        } else {
                            currentArg.append(c);
                            inWord = true;
                        }
                    } else {
                        currentArg.append(c);
                        inWord = true;
                    }
                } else {
                    escapeNext = true;
                }
            } 
            else if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
                inWord = true;
            } 
            else if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
                inWord = true;
            } 
            else if (c == ' ' && !inSingleQuotes && !inDoubleQuotes) {
                if (inWord) {
                    args.add(currentArg.toString());
                    currentArg.setLength(0); 
                    inWord = false;
                }
            } 
            else {
                currentArg.append(c);
                inWord = true;
            }
        }
        
        if (inWord) {
            args.add(currentArg.toString());
        }
        
        return args;
    }

    private static boolean isJobRunning(Process process) {
        try {
            return !process.waitFor(50, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            return process.isAlive();
        }
    }

    private static boolean isBuiltin(String command) {
        return command.equals("echo") || command.equals("exit") || command.equals("type") || 
               command.equals("pwd") || command.equals("cd") || command.equals("jobs");
    }

    private static void executeBuiltin(java.util.List<String> args, java.io.PrintStream out, java.io.PrintStream err) {
        String command = args.get(0);
        
        if (command.equals("exit")) {
            System.exit(0);
        } 
        else if (command.equals("echo")) {
            out.println(String.join(" ", args.subList(1, args.size())));
        } 
        else if (command.equals("pwd")) {
            out.println(currentDirectory);
        } 
        else if (command.equals("cd")) {
            String targetDir = args.size() > 1 ? args.get(1) : "";
            String originalTarget = targetDir; 
            if (targetDir.startsWith("~")) targetDir = targetDir.replaceFirst("~", System.getenv("HOME"));
            Path currentPath = Paths.get(currentDirectory);
            Path resolvedPath = currentPath.resolve(targetDir).normalize();
            if (Files.exists(resolvedPath) && Files.isDirectory(resolvedPath)) {
                currentDirectory = resolvedPath.toAbsolutePath().toString();
            } else {
                err.println("cd: " + originalTarget + ": No such file or directory");
            }
        } 
        else if (command.equals("jobs")) {
            int totalJobs = backgroundJobs.size();
            java.util.List<Job> jobsToRemove = new java.util.ArrayList<>();
            for (int i = 0; i < totalJobs; i++) {
                Job job = backgroundJobs.get(i);
                char marker = ' '; 
                if (i == totalJobs - 1) marker = '+'; 
                else if (i == totalJobs - 2) marker = '-'; 
                
                if (isJobRunning(job.process)) {
                    out.printf("[%d]%c  %-24s%s\n", job.id, marker, "Running", job.command);
                } else {
                    String cleanCommand = job.command;
                    if (cleanCommand.endsWith(" &")) cleanCommand = cleanCommand.substring(0, cleanCommand.length() - 2);
                    else if (cleanCommand.endsWith("&")) cleanCommand = cleanCommand.substring(0, cleanCommand.length() - 1);
                    out.printf("[%d]%c  %-24s%s\n", job.id, marker, "Done", cleanCommand);
                    jobsToRemove.add(job);
                }
            }
            backgroundJobs.removeAll(jobsToRemove);
        } 
        else if (command.equals("type")) {
            if (args.size() < 2) return; 
            String target = args.get(1);
            if (isBuiltin(target)) {
                out.println(target + " is a shell builtin");
            } else {
                String exePath = getExecutablePath(target);
                if (exePath != null) out.println(target + " is " + exePath);
                else err.println(target + ": not found");
            }
        }
    }

    static class Job {
        int id;
        long pid;
        String command;
        Process process;

        Job(int id, long pid, String command, Process process) {
            this.id = id;
            this.pid = pid;
            this.command = command;
            this.process = process;
        }
    }
}