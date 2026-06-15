import java.util.Scanner;


public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        // TODO: Uncomment the code below to pass the first stage
        
        while(true){
            System.out.print("$ ");
            String inp = sc.nextLine(); 

            if(inp.equals("exit")){
                break;
            }else if(inp.startsWith("echo ")){
                System.out.println(inp.substring(5));
            }else if (inp.startsWith("type ")) {
                if(inp.substring(5).startsWith("echo")){
                    System.out.println("echo is a shell builtin");
                    
                }
                else if(inp.substring(5).startsWith("exit")){
                    System.out.println("exit is a shell builtin");
                }
                else if(inp.substring(5).startsWith("type")){
                    System.out.println("type is a shell builtin");
                }
                else{
                    System.out.println(inp.substring(5) +": command not found");
                }
            }
            else{
                System.out.println(inp +": command not found");
            }
            
        }

        
        

    }
}
