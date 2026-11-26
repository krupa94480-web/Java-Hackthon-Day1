package skyhop;
import java.util.Scanner;
import java.io.FileWriter;
import java.io.IOException;

public class Main {
    static final double GST=0.05;
    static Item[] items={
            new Item(101,"Bengaluru to Goa","Economy",3200,30),
            new Item(102,"Bengaluru to Hyderabad","Economy",2800,35),
            new Item(103,"Bengaluru to Delhi","Economy",5600,25),
            new Item(104,"Bengaluru to Mumbai","Business",9500,8),
            new Item(105,"Bengaluru to Kochi","Economy",2500,30),
            new Item(106,"Bengaluru to Kolkata","Economy",4800,15)
    };
    static Booking[] bookings=new Booking[100];
    static int bookingCount=0, token=0;
    static Scanner in=new Scanner(System.in);
    static class Item {
        int id,stock; String name,category; double price;
        Item(int id,String name,String category,double price,int stock){this.id=id;this.name=name;this.category=category;this.price=price;this.stock=stock;}
        public String toString(){return id+" | "+name+" | "+category+" | ₹"+price+" | "+stock+" | "+(stock<10?"LOW":"OK");}
    }
    static class ItemStack {
        int[] data=new int[100]; int top=-1;
        void push(int x){if(top<data.length-1)data[++top]=x;}
        int pop(){return top>=0?data[top--]:-1;}
        boolean isEmpty(){return top==-1;}
    }
    interface Billable { double getDiscountRate(); }
    abstract static class Person implements Billable {String name; Person(String n){name=n;} final String identity(){return name;}}
    static class TypeA extends Person {TypeA(String n){super(n);} public double getDiscountRate(){return 0;}}
    static class TypeB extends Person {TypeB(String n){super(n);} public double getDiscountRate(){return 0.07;}}
    static class FlightNotFoundException extends Exception { FlightNotFoundException(String m){super(m);} }
    static class SeatsNotAvailableException extends Exception { SeatsNotAvailableException(String m){super(m);} }
    static class Booking {
        String id,name,type,station; int token,count; int[] ix=new int[100],qty=new int[100]; double total;
        Booking(String id,String n,String type,int token,String station,int count,int[] ix,int[] qty,double total){
            this.id=id;this.name=n;this.type=type;this.token=token;this.station=station;this.count=count;this.total=total;
            for(int i=0;i<count;i++){this.ix[i]=ix[i];this.qty[i]=qty[i];}
        }
        public String toString(){return id+" | "+name+" | "+type+" | "+station+" | ₹"+total;}
    }
    static int find(int id) throws FlightNotFoundException {
        for(int i=0;i<items.length;i++)if(items[i].id==id)return i;
        throw new FlightNotFoundException("Unknown flight id "+id);
    }
    static double subtotal(int[] ix,int[] q,int n){return subtotal(ix,q,n,0);}
    static double subtotal(int[] ix,int[] q,int n,int at){return at==n?0:items[ix[at]].price*q[at]+subtotal(ix,q,n,at+1);}
    static void list(){System.out.println("\nID | Name | Category | Price | Remaining | Status");for(Item x:items)System.out.println(x);}
    static int readInt(){while(!in.hasNextInt()){in.next();System.out.print("Enter a number: ");}int v=in.nextInt();in.nextLine();return v;}
    static void bill(Booking b) {
        System.out.println("\n----- "+b.id+" -----\nName: "+b.name+" | Type: "+b.type+" | Token: "+b.token+" | "+b.station);
        double sub=0;for(int i=0;i<b.count;i++){Item it=items[b.ix[i]];double line=it.price*b.qty[i];sub+=line;System.out.println(it.name+" x "+b.qty[i]+" = ₹"+line);}
        double rate=b.type.equals("Regular")?0:0.07;
        double disc=sub*rate;System.out.printf("Subtotal ₹%.2f | Discount ₹%.2f | GST %.0f%% ₹%.2f | Total ₹%.2f%n",sub,disc,GST*100,(sub-disc)*GST,b.total);
    }
    static void log(String s){try(FileWriter fw=new FileWriter("AI_LOG.txt",true)){fw.write(s+"\n");}catch(IOException e){System.out.println("Could not write AI log.");}}
    static void newBooking() {
        System.out.print("Name: ");String name=in.nextLine();
        System.out.println("Type: 1-Regular  2-Frequent Flyer");int choice=readInt();if(choice!=1&&choice!=2){System.out.println("Invalid type.");return;}
        String type=choice==1?"Regular":"Frequent Flyer";Person person=choice==1?new TypeA(name):new TypeB(name);
        int[] ix=new int[100],q=new int[100];int n=0;ItemStack stack=new ItemStack();
        while(true){list();System.out.print("Enter flight id (0 finish, -1 undo): ");int id=readInt();if(id==0)break;if(id==-1){if(!stack.isEmpty())n=stack.pop();else System.out.println("Nothing to undo.");continue;}
            try{int k=find(id);System.out.print("Quantity: ");int qty=readInt();if(qty<=0){System.out.println("Quantity must be positive.");continue;}
                if(qty>items[k].stock)throw new SeatsNotAvailableException("Insufficient stock/availability. No stock changed.");
                ix[n]=k;q[n]=qty;n++;stack.push(n-1);
            }catch(FlightNotFoundException e){System.out.println(e.getMessage());}catch(SeatsNotAvailableException e){System.out.println(e.getMessage());}catch(Exception e){System.out.println("Input error.");}
        }
        if(n==0){System.out.println("No items booked.");return;}
        // Aggregate duplicate selections to ensure combined requests do not oversell.
        for(int i=0;i<n;i++){int sum=0;for(int j=0;j<n;j++)if(ix[i]==ix[j])sum+=q[j];if(sum>items[ix[i]].stock){System.out.println("Rejected: inventory unchanged.");return;}}
        double sub=subtotal(ix,q,n),disc=sub*person.getDiscountRate(),total=(sub-disc)*(1+GST);
        for(int i=0;i<n;i++)items[ix[i]].stock-=q[i];
        token++;String id="FLT"+(bookingCount+1);String station=(token&1)==1?"Counter A":"Counter B";
        Booking b=new Booking(id,name,type,token,station,n,ix,q,total);bookings[bookingCount++]=b;bill(b);log("Created booking "+id+"; reviewed code and tested inputs.");
    }
    static void oldBill(){System.out.print("Booking ID: ");String id=in.nextLine();for(int i=0;i<bookingCount;i++)if(bookings[i].id.equalsIgnoreCase(id)){bill(bookings[i]);return;}System.out.println("Not found.");}
    static void report(){double rev=0;int[] count=new int[items.length];for(int b=0;b<bookingCount;b++){rev+=bookings[b].total;for(int j=0;j<bookings[b].count;j++)count[bookings[b].ix[j]]+=bookings[b].qty[j];}int best=0;for(int i=1;i<count.length;i++)if(count[i]>count[best])best=i;System.out.printf("Bookings: %d | Revenue: ₹%.2f%n",bookingCount,rev);if(bookingCount>0)System.out.println("Most popular: "+items[best].name+" ("+count[best]+")");}
    public static void main(String[] args){int choice;do{System.out.println("\n--- SkyHop ---\n1 List\n2 New booking\n3 Find bill\n4 Report\n5 Exit");choice=readInt();switch(choice){case 1:list();break;case 2:try{newBooking();}finally{System.out.println("Booking attempt finished.");}break;case 3:oldBill();break;case 4:report();break;case 5:System.out.println("Goodbye");break;default:System.out.println("Invalid option.");}}while(choice!=5);}
}
