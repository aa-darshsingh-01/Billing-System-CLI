import java.util.Date;
import java.util.Scanner;

public class BillingSystemCLI {

    static final double GST_RATE = 0.18;      // 18% tax rate
    static final int MAX_PRODUCTS = 50;
    static final int MAX_TRANSACTIONS = 100;
    static final int MAX_ITEMS = 20;

    static Product[] inventory = new Product[MAX_PRODUCTS];
    static int productCount = 0;
    static Transaction[] transactions = new Transaction[MAX_TRANSACTIONS];
    static int transactionCount = 0;
    static int invoiceCounter = 1001;

    public static void main(String[] args) {
        // Thread shows a short loading message while the system starts
        LoadingThread loader = new LoadingThread();
        loader.start();
        try {
            loader.join();
        } catch (InterruptedException e) {
            System.out.println("Loading interrupted.");
        }

        seedSampleProducts();
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        System.out.println("==========================================");
        System.out.println("   CLI BILLING SYSTEM (PURCHASE & SALE)   ");
        System.out.println("==========================================");

        while (running) {
            printMenu();
            System.out.print("Enter choice: ");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    addNewProduct(scanner);
                    break;
                case "2":
                    viewInventory();
                    break;
                case "3":
                    processPurchaseBill(scanner);
                    break;
                case "4":
                    processSaleBill(scanner);
                    break;
                case "5":
                    viewTransactionHistory(scanner);
                    break;
                case "6":
                    running = false;
                    System.out.println("Exiting Billing System. Goodbye!");
                    break;
                default:
                    System.out.println("Invalid choice. Please enter 1 to 6.");
            }
        }
        scanner.close();
    }

    static void printMenu() {
        System.out.println("\n--- MAIN MENU ---");
        System.out.println("1. Add New Product");
        System.out.println("2. View Product Inventory");
        System.out.println("3. Create Purchase Bill (Stock In)");
        System.out.println("4. Create Sale Bill (Stock Out / Invoice)");
        System.out.println("5. View Billing / Transaction History");
        System.out.println("6. Exit");
    }

    static void seedSampleProducts() {
        inventory[0] = new Product("P101", "Wireless Mouse", 400.00, 550.00, 25);
        inventory[1] = new Product("P102", "Mechanical Keyboard", 1800.00, 2400.00, 15);
        inventory[2] = new Product("P103", "USB-C Hub", 950.00, 1350.00, 30);
        productCount = 3;
    }

    // Searches the inventory array and returns the product (or null if not found)
    static Product findProduct(String id) {
        for (int i = 0; i < productCount; i++) {
            if (inventory[i].getId().equalsIgnoreCase(id)) {
                return inventory[i];
            }
        }
        return null;
    }

    static void addNewProduct(Scanner scanner) {
        System.out.println("\n--- ADD NEW PRODUCT ---");
        if (productCount == MAX_PRODUCTS) {
            System.out.println("Inventory is full. Cannot add more products.");
            return;
        }

        System.out.print("Enter Product ID: ");
        String id = scanner.nextLine().trim().toUpperCase();
        if (id.isEmpty()) {
            System.out.println("Product ID cannot be empty.");
            return;
        }
        if (findProduct(id) != null) {
            System.out.println("Product with ID '" + id + "' already exists.");
            return;
        }

        System.out.print("Enter Product Name: ");
        String name = scanner.nextLine().trim();
        if (name.isEmpty()) {
            System.out.println("Product name cannot be empty.");
            return;
        }

        double purchasePrice = readPositiveDouble(scanner,
                "Enter Purchase (Cost) Price: ");
        double salePrice = readPositiveDouble(scanner, "Enter Sale Price: ");
        int initialStock = readPositiveInt(scanner, "Enter Opening Stock Quantity: ");

        Product product = new Product(id, name, purchasePrice, salePrice, initialStock);
        inventory[productCount] = product;
        productCount++;
        System.out.println("Product added successfully: " + product);
    }

    static void viewInventory() {
        System.out.println("\n--- CURRENT INVENTORY ---");
        if (productCount == 0) {
            System.out.println("No products in inventory.");
            return;
        }
        System.out.printf("%-8s %-22s %12s %12s %10s%n",
                "ID", "Name", "Buy Price", "Sell Price", "Stock");
        System.out.println("-".repeat(70));
        for (int i = 0; i < productCount; i++) {
            Product p = inventory[i];
            System.out.printf("%-8s %-22s %12.2f %12.2f %10d%n",
                    p.getId(), p.getName(), p.getPurchasePrice(),
                    p.getSalePrice(), p.getStock());
        }
    }

    static void processPurchaseBill(Scanner scanner) {
        System.out.println("\n--- NEW PURCHASE BILL (STOCK IN) ---");
        System.out.print("Enter Supplier Name: ");
        String partyName = scanner.nextLine().trim();
        if (partyName.isEmpty()) {
            partyName = "General Supplier";
        }

        BillItem[] items = new BillItem[MAX_ITEMS];
        int itemCount = 0;

        while (itemCount < MAX_ITEMS) {
            System.out.print("Enter Product ID (or press Enter to finish): ");
            String id = scanner.nextLine().trim().toUpperCase();
            if (id.isEmpty()) {
                break;
            }

            Product product = findProduct(id);
            if (product == null) {
                System.out.println("Product not found. Add it via Menu Option 1.");
                continue;
            }

            int qty = readPositiveInt(scanner, "Enter Quantity Purchased: ");
            double unitCost = readPositiveDouble(scanner,
                    "Enter Unit Purchase Price [Current: "
                    + String.format("%.2f", product.getPurchasePrice()) + "]: ");

            product.setPurchasePrice(unitCost);
            product.increaseStock(qty);
            items[itemCount] = new BillItem(product.getId(), product.getName(),
                    qty, unitCost);
            itemCount++;
            System.out.println("Added " + qty + " x " + product.getName()
                    + " to purchase bill.");
        }

        if (itemCount == 0) {
            System.out.println("Purchase bill cancelled (no items added).");
            return;
        }

        saveAndPrintBill("PUR-" + invoiceCounter, "PURCHASE", partyName,
                items, itemCount);
    }

    static void processSaleBill(Scanner scanner) {
        System.out.println("\n--- NEW SALE BILL (INVOICE) ---");
        System.out.print("Enter Customer Name: ");
        String partyName = scanner.nextLine().trim();
        if (partyName.isEmpty()) {
            partyName = "Walk-in Customer";
        }

        BillItem[] items = new BillItem[MAX_ITEMS];
        int itemCount = 0;

        while (itemCount < MAX_ITEMS) {
            System.out.print("Enter Product ID (or press Enter to finish): ");
            String id = scanner.nextLine().trim().toUpperCase();
            if (id.isEmpty()) {
                break;
            }

            Product product = findProduct(id);
            if (product == null) {
                System.out.println("Product not found.");
                continue;
            }
            if (product.getStock() <= 0) {
                System.out.println("Out of stock: " + product.getName());
                continue;
            }

            System.out.println("Available stock for " + product.getName() + ": "
                    + product.getStock()
                    + " | Sale Price: "
                    + String.format("%.2f", product.getSalePrice()));
            int qty = readPositiveInt(scanner, "Enter Quantity to Sell: ");

            try {
                product.decreaseStock(qty);   // throws exception if stock is not enough
            } catch (InsufficientStockException e) {
                System.out.println(e.getMessage());
                continue;
            }

            items[itemCount] = new BillItem(product.getId(), product.getName(),
                    qty, product.getSalePrice());
            itemCount++;
            System.out.println("Added " + qty + " x " + product.getName()
                    + " to sale bill.");
        }

        if (itemCount == 0) {
            System.out.println("Sale bill cancelled (no items added).");
            return;
        }

        saveAndPrintBill("SAL-" + invoiceCounter, "SALE", partyName, items, itemCount);
    }

    // Creates the Transaction object, stores it in the array and prints the receipt
    static void saveAndPrintBill(String billNumber, String type, String partyName,
                                 BillItem[] items, int itemCount) {
        if (transactionCount == MAX_TRANSACTIONS) {
            System.out.println("Transaction history is full. Bill could not be saved.");
            return;
        }
        Transaction tx = new Transaction(billNumber, type, partyName,
                items, itemCount, GST_RATE);
        transactions[transactionCount] = tx;
        transactionCount++;
        invoiceCounter++;
        printBillReceipt(tx);
    }

    static void viewTransactionHistory(Scanner scanner) {
        System.out.println("\n--- BILLING / TRANSACTION HISTORY ---");
        if (transactionCount == 0) {
            System.out.println("No transactions recorded yet.");
            return;
        }

        System.out.printf("%-10s %-10s %-20s %-19s %12s%n",
                "Bill No", "Type", "Party", "Date & Time", "Grand Total");
        System.out.println("-".repeat(73));
        for (int i = 0; i < transactionCount; i++) {
            Transaction tx = transactions[i];
            System.out.printf("%-10s %-10s %-20s %-19s %12.2f%n",
                    tx.getBillNumber(),
                    tx.getType(),
                    truncate(tx.getPartyName(), 20),
                    tx.getTimestamp(),
                    tx.getGrandTotal());
        }

        System.out.print("\nEnter Bill No to view full details "
                + "(or press Enter to return): ");
        String billNo = scanner.nextLine().trim().toUpperCase();
        if (!billNo.isEmpty()) {
            for (int i = 0; i < transactionCount; i++) {
                if (transactions[i].getBillNumber().equalsIgnoreCase(billNo)) {
                    printBillReceipt(transactions[i]);
                    return;
                }
            }
            System.out.println("Bill '" + billNo + "' not found.");
        }
    }

    static void printBillReceipt(Transaction tx) {
        System.out.println("\n=======================================================");
        System.out.println("                 BILL / INVOICE RECEIPT                ");
        System.out.println("=======================================================");
        System.out.println("Bill No   : " + tx.getBillNumber()
                + " (" + tx.getType() + ")");
        System.out.println("Party     : " + tx.getPartyName());
        System.out.println("Date/Time : " + tx.getTimestamp());
        System.out.println("-------------------------------------------------------");
        System.out.printf("%-20s %6s %11s %13s%n", "Item", "Qty", "Rate", "Amount");
        System.out.println("-------------------------------------------------------");
        for (int i = 0; i < tx.getItemCount(); i++) {
            BillItem item = tx.getItems()[i];
            System.out.printf("%-20s %6d %11.2f %13.2f%n",
                    truncate(item.getProductName(), 20),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getLineTotal());
        }
        System.out.println("-------------------------------------------------------");
        System.out.printf("%-40s %13.2f%n", "Subtotal:", tx.getSubtotal());
        int taxPercent = (int) (tx.getTaxRate() * 100);
        System.out.printf("%-40s %13.2f%n", "Tax (" + taxPercent + "%):",
                tx.getTaxAmount());
        System.out.printf("%-40s %13.2f%n", "Grand Total:", tx.getGrandTotal());
        System.out.println("=======================================================");
    }

    static double readPositiveDouble(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                double val = Double.parseDouble(input);
                if (val > 0) {
                    return val;
                }
                System.out.println("Please enter a number greater than 0.");
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Try again.");
            }
        }
    }

    static int readPositiveInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                int val = Integer.parseInt(input);
                if (val > 0) {
                    return val;
                }
                System.out.println("Please enter a number greater than 0.");
            } catch (NumberFormatException e) {
                System.out.println("Invalid integer. Try again.");
            }
        }
    }

    static String truncate(String text, int maxLen) {
        if (text.length() <= maxLen) {
            return text;
        }
        return text.substring(0, maxLen - 3) + "...";
    }
}

// Thread class: prints a small loading message at startup
class LoadingThread extends Thread {
    public void run() {
        System.out.print("Loading inventory");
        try {
            for (int i = 0; i < 3; i++) {
                Thread.sleep(300);
                System.out.print(".");
            }
        } catch (InterruptedException e) {
            System.out.println("Loading interrupted.");
        }
        System.out.println(" Done!");
    }
}

// Custom exception: thrown when a sale needs more units than available
class InsufficientStockException extends Exception {
    InsufficientStockException(String message) {
        super(message);
    }
}

class Product {
    private String id;
    private String name;
    private double purchasePrice;
    private double salePrice;
    private int stock;

    Product(String id, String name, double purchasePrice, double salePrice, int stock) {
        this.id = id;
        this.name = name;
        this.purchasePrice = purchasePrice;
        this.salePrice = salePrice;
        this.stock = stock;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public double getPurchasePrice() { return purchasePrice; }
    public void setPurchasePrice(double price) { this.purchasePrice = price; }
    public double getSalePrice() { return salePrice; }
    public int getStock() { return stock; }
    public void increaseStock(int qty) { this.stock += qty; }

    public void decreaseStock(int qty) throws InsufficientStockException {
        if (qty > stock) {
            throw new InsufficientStockException(
                    "Insufficient stock! Only " + stock + " available.");
        }
        this.stock -= qty;
    }

    public String toString() {
        return String.format("[%s] %s | Buy: %.2f | Sell: %.2f | Stock: %d",
                id, name, purchasePrice, salePrice, stock);
    }
}

class BillItem {
    private String productId;
    private String productName;
    private int quantity;
    private double unitPrice;

    BillItem(String productId, String productName, int quantity, double unitPrice) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public String getProductId() { return productId; }
    public String getProductName() { return productName; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
    public double getLineTotal() { return quantity * unitPrice; }
}

class Transaction {
    private String billNumber;
    private String type;          // "PURCHASE" or "SALE"
    private String partyName;
    private BillItem[] items;
    private int itemCount;
    private double taxRate;
    private String timestamp;
    private double subtotal;
    private double taxAmount;
    private double grandTotal;

    Transaction(String billNumber, String type, String partyName,
                BillItem[] items, int itemCount, double taxRate) {
        this.billNumber = billNumber;
        this.type = type;
        this.partyName = partyName;
        this.items = items;
        this.itemCount = itemCount;
        this.taxRate = taxRate;
        this.timestamp = String.format("%tF %<tT", new Date());

        double sum = 0.0;
        for (int i = 0; i < itemCount; i++) {
            sum += items[i].getLineTotal();
        }
        this.subtotal = sum;
        this.taxAmount = sum * taxRate;
        this.grandTotal = subtotal + taxAmount;
    }

    public String getBillNumber() { return billNumber; }
    public String getType() { return type; }
    public String getPartyName() { return partyName; }
    public BillItem[] getItems() { return items; }
    public int getItemCount() { return itemCount; }
    public double getTaxRate() { return taxRate; }
    public String getTimestamp() { return timestamp; }
    public double getSubtotal() { return subtotal; }
    public double getTaxAmount() { return taxAmount; }
    public double getGrandTotal() { return grandTotal; }
}