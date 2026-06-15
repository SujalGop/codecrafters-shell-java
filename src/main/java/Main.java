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
            }
            else{
                System.out.println(inp +": command not found");
            }
        }

        
        

    }
}
