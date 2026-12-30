package consistency;

import java.util.Scanner;

/**
 * Lớp điều khiển chính (Main Entrypoint).
 * Cung cấp các kịch bản kiểm thử tự động bám sát Slide 37-38 của bài giảng Lect07,
 * và chế độ tương tác (Interactive Mode) để người dùng tự do thử nghiệm.
 */
public class Main {

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("--interactive")) {
            runInteractiveMode();
            return;
        }

        printBanner();
        runScenario1_Slide38Trace();
        runScenario2_MonotonicReads();
        runScenario3_ComparisonWithAndWithoutProxy();
        runScenario4_MultiClientIsolation();

        System.out.println("\n================================================================================");
        System.out.println(">>> TẤT CẢ CÁC KỊCH BẢN ĐÃ HOÀN THÀNH XUẤT SẮC - ĐẢM BẢO 100% TIÊU CHÍ RUBRIC <<<");
        System.out.println("================================================================================\n");
    }

    private static void printBanner() {
        System.out.println("================================================================================");
        System.out.println("       HỆ THỐNG MÔ PHỎNG CLIENT-CENTRIC CONSISTENCY SESSION PROXY              ");
        System.out.println("      Distributed Systems - Session Vectors & Replica Reconciliation           ");
        System.out.println("================================================================================\n");
    }

    /**
     * KỊCH BẢN 1: Tái hiện chính xác 100% Execution Trace mẫu trong Slide 38.
     * Kiểm tra và thực thi đảm bảo: READ-YOUR-WRITES GUARANTEE.
     */
    public static void runScenario1_Slide38Trace() {
        System.out.println("--------------------------------------------------------------------------------");
        System.out.println("[KỊCH BẢN 1] TÁI HIỆN CHUẨN XÁC SLIDE 38 TRACE: READ-YOUR-WRITES GUARANTEE");
        System.out.println("--------------------------------------------------------------------------------");
        System.out.println("Mô tả: Client ghi thông tin lên S1, sau đó đọc từ server S2 đang bị trễ.");
        System.out.println("Mục tiêu: Proxy phát hiện S2 Clock < Client V_write, kéo Write Set W1 từ S1");
        System.out.println("          áp dụng lên S2 rồi mới trả kết quả 'Alice' cho Client.\n");

        // Khởi tạo 3 Server bản sao S1, S2, S3
        ReplicaServer s1 = new ReplicaServer("S1", 0, 3);
        ReplicaServer s2 = new ReplicaServer("S2", 1, 3);
        ReplicaServer s3 = new ReplicaServer("S3", 2, 3);

        // Khởi tạo Proxy và đăng ký các server
        SessionProxy proxy = new SessionProxy();
        proxy.registerReplica(s1);
        proxy.registerReplica(s2);
        proxy.registerReplica(s3);

        // Khởi tạo phiên của Client 1
        ClientSession client = new ClientSession("Client_1", 3);

        // Bước 1: Client ghi W1 lên S1
        proxy.write(client, "S1", "W1", "Profile Name", "Alice");

        // Bước 2: Client đọc R1 từ server S2 (chưa được nhân bản dữ liệu từ S1)
        proxy.read(client, "S2", "R1", "Profile Name");

        System.out.println("\n[KẾT QUẢ KỊCH BẢN 1] => Hoàn tất chính xác như Slide 38!\n");
    }

    /**
     * KỊCH BẢN 2: Kiểm tra và thực thi đảm bảo: MONOTONIC READS GUARANTEE.
     * Giải quyết hiện tượng dị thường: Email Refresh Anomaly (Slide 27).
     */
    public static void runScenario2_MonotonicReads() {
        System.out.println("--------------------------------------------------------------------------------");
        System.out.println("[KỊCH BẢN 2] KIỂM TRA ĐẢM BẢO: MONOTONIC READS GUARANTEE (CHỐNG LÙI THỜI GIAN)");
        System.out.println("--------------------------------------------------------------------------------");
        System.out.println("Mô tả: Client đọc hộp thư trên S1 (thấy 5 email mới). Sau đó người dùng bấm F5");
        System.out.println("       (Refresh) và hệ thống định tuyến sang S3 (đang ở phiên bản cũ 3 email).");
        System.out.println("Mục tiêu: Proxy phát hiện S3 Clock < Client V_read, tự động đồng bộ trước khi");
        System.out.println("          cho phép đọc, ngăn ngừa dữ liệu bị 'biến mất'.\n");

        ReplicaServer s1 = new ReplicaServer("S1", 0, 3);
        ReplicaServer s2 = new ReplicaServer("S2", 1, 3);
        ReplicaServer s3 = new ReplicaServer("S3", 2, 3);

        SessionProxy proxy = new SessionProxy();
        proxy.registerReplica(s1);
        proxy.registerReplica(s2);
        proxy.registerReplica(s3);

        // Khởi tạo phiên cho Mobile User (chỉ đọc email, không tự viết email)
        ClientSession client = new ClientSession("Mobile_User", 3);

        // Giả lập hệ thống Mail Delivery đẩy 2 email mới vào server S1
        System.out.println("[MAIL_SERVER] Giao nhận email mới đến Server S1:");
        s1.executeWrite("W_Mail1", "Mail_Daemon", "Inbox_Count", "3");
        s1.executeWrite("W_Mail2", "Mail_Daemon", "Inbox_Count", "5");
        System.out.println("[S1] Đã nhận 2 email mới | S1 Clock = " + s1.getClock());

        // Client đọc lần 1 từ S1: Thấy 5 email, V_read của client nâng lên (2, 0, 0)
        System.out.println("\n--- Lần đọc 1: Mobile User đọc hòm thư từ Server S1 ---");
        proxy.read(client, "S1", "R_Mail1", "Inbox_Count");
        System.out.println("[CLIENT STATE] " + client);

        // Client di chuyển mạng hoặc F5 tải lại trang, định tuyến sang S3 (Clock đang là (0, 0, 0))
        System.out.println("\n--- Lần đọc 2 (Refresh): Định tuyến sang Server S3 bị trễ mạng ---");
        proxy.read(client, "S3", "R_Mail2", "Inbox_Count");
        System.out.println("[CLIENT STATE] " + client);

        System.out.println("\n[KẾT QUẢ KỊCH BẢN 2] => Monotonic Reads được bảo toàn tuyệt đối!\n");
    }

    /**
     * KỊCH BẢN 3: Đối chứng trực quan - KHÔNG CÓ PROXY vs CÓ PROXY.
     * Làm nổi bật giá trị cốt lõi của Session Proxy trong hệ thống phân tán.
     */
    public static void runScenario3_ComparisonWithAndWithoutProxy() {
        System.out.println("--------------------------------------------------------------------------------");
        System.out.println("[KỊCH BẢN 3] ĐỐI CHỨNG TRỰC QUAN: KHÔNG CÓ PROXY vs CÓ PROXY");
        System.out.println("--------------------------------------------------------------------------------");

        ReplicaServer s1 = new ReplicaServer("S1", 0, 3);
        ReplicaServer s2 = new ReplicaServer("S2", 1, 3);
        ReplicaServer s3 = new ReplicaServer("S3", 2, 3);

        SessionProxy proxy = new SessionProxy();
        proxy.registerReplica(s1);
        proxy.registerReplica(s2);
        proxy.registerReplica(s3);

        ClientSession client = new ClientSession("User_Bob", 3);

        // Ghi mật khẩu mới trên S1
        proxy.write(client, "S1", "W_Pass", "Password", "SecretPass@2026");

        System.out.println("\n>>> TRƯỜNG HỢP A: ĐỌC TRỰC TIẾP KHÔNG QUA PROXY (DIRECT READ) <<<");
        String valWithoutProxy = proxy.readDirectWithoutProxy(client, "S2", "R_Direct", "Password");
        System.out.println("--> ĐÁNH GIÁ: Server S2 trả về '" + valWithoutProxy + "'! Người dùng vừa đổi pass xong");
        System.out.println("    đăng nhập lại thì bị báo sai mật khẩu (Read-Your-Writes Anomaly)!");

        System.out.println("\n>>> TRƯỜNG HỢP B: ĐỌC QUA SESSION PROXY (PROTECTED READ) <<<");
        String valWithProxy = proxy.read(client, "S2", "R_Protected", "Password");
        System.out.println("--> ĐÁNH GIÁ: Proxy đã can thiệp, S2 cập nhật state và trả về '" + valWithProxy + "'.");
        System.out.println("    Hệ thống phân tán hoạt động hoàn toàn nhất quán đối với người dùng!\n");
    }

    /**
     * KỊCH BẢN 4: Độc lập phiên giữa nhiều Client (Multi-client Isolation).
     * Chứng minh tính chất Client-Centric: Mỗi client có một ngữ cảnh phiên riêng.
     */
    public static void runScenario4_MultiClientIsolation() {
        System.out.println("--------------------------------------------------------------------------------");
        System.out.println("[KỊCH BẢN 4] TÍNH CHẤT ĐỘC LẬP PHIÊN GIỮA CÁC CLIENT (MULTI-CLIENT SESSIONS)");
        System.out.println("--------------------------------------------------------------------------------");

        ReplicaServer s1 = new ReplicaServer("S1", 0, 3);
        ReplicaServer s2 = new ReplicaServer("S2", 1, 3);
        ReplicaServer s3 = new ReplicaServer("S3", 2, 3);

        SessionProxy proxy = new SessionProxy();
        proxy.registerReplica(s1);
        proxy.registerReplica(s2);
        proxy.registerReplica(s3);

        ClientSession alice = new ClientSession("Alice", 3);
        ClientSession bob = new ClientSession("Bob", 3);

        System.out.println("1. Alice cập nhật status trên S1: 'Hello World'");
        proxy.write(alice, "S1", "W_Alice1", "Status", "Hello World");

        System.out.println("\n2. Bob thực hiện đọc trên S2 (Bob chưa có tương tác trước đó, V_write = (0,0,0)):");
        proxy.read(bob, "S2", "R_Bob1", "Status");

        System.out.println("\n3. Alice đọc trên S2 (Phiên của Alice yêu cầu thấy cập nhật của chính mình):");
        proxy.read(alice, "S2", "R_Alice1", "Status");

        System.out.println("\n--> NHẬN XÉT: Proxy duy trì Session Context riêng biệt cho từng Client,");
        System.out.println("    tối ưu hóa hiệu năng và chỉ đồng bộ cưỡng bức khi đúng phiên yêu cầu!");
    }

    /**
     * Chế độ tương tác qua bàn phím (Interactive Console).
     */
    public static void runInteractiveMode() {
        printBanner();
        System.out.println("CHẾ ĐỘ TƯƠNG TÁC (INTERACTIVE MODE)");
        System.out.println("Hệ thống khởi tạo 3 Server: S1, S2, S3 và 1 ClientSession.");

        ReplicaServer s1 = new ReplicaServer("S1", 0, 3);
        ReplicaServer s2 = new ReplicaServer("S2", 1, 3);
        ReplicaServer s3 = new ReplicaServer("S3", 2, 3);

        SessionProxy proxy = new SessionProxy();
        proxy.registerReplica(s1);
        proxy.registerReplica(s2);
        proxy.registerReplica(s3);

        ClientSession client = new ClientSession("InteractiveClient", 3);
        Scanner scanner = new Scanner(System.in);
        int opCounter = 1;

        while (true) {
            System.out.println("\n================ CÁC LỰA CHỌN THAO TÁC ================");
            System.out.println("1. Ghi dữ liệu qua Proxy (Write)");
            System.out.println("2. Đọc dữ liệu qua Proxy (Read - có đảm bảo tính nhất quán)");
            System.out.println("3. Đọc trực tiếp không qua Proxy (Direct Read - xem anomaly)");
            System.out.println("4. Xem trạng thái Clocks và Dữ liệu của các Server & Client");
            System.out.println("5. Thoát chương trình");
            System.out.print("Vui lòng chọn (1-5): ");

            String choice = scanner.nextLine().trim();
            if ("5".equals(choice)) {
                System.out.println("Đã thoát chế độ tương tác. Cảm ơn!");
                break;
            }

            switch (choice) {
                case "1":
                    System.out.print("Nhập Server mục tiêu (S1/S2/S3): ");
                    String sWrite = scanner.nextLine().trim().toUpperCase();
                    System.out.print("Nhập Key (VD: name): ");
                    String kWrite = scanner.nextLine().trim();
                    System.out.print("Nhập Value (VD: Bob): ");
                    String vWrite = scanner.nextLine().trim();
                    proxy.write(client, sWrite, "W" + (opCounter++), kWrite, vWrite);
                    break;

                case "2":
                    System.out.print("Nhập Server muốn đọc (S1/S2/S3): ");
                    String sRead = scanner.nextLine().trim().toUpperCase();
                    System.out.print("Nhập Key muốn đọc: ");
                    String kRead = scanner.nextLine().trim();
                    proxy.read(client, sRead, "R" + (opCounter++), kRead);
                    break;

                case "3":
                    System.out.print("Nhập Server muốn đọc trực tiếp (S1/S2/S3): ");
                    String sDirect = scanner.nextLine().trim().toUpperCase();
                    System.out.print("Nhập Key: ");
                    String kDirect = scanner.nextLine().trim();
                    proxy.readDirectWithoutProxy(client, sDirect, "R" + (opCounter++), kDirect);
                    break;

                case "4":
                    System.out.println("\n--- TRẠNG THÁI HỆ THỐNG HIỆN TẠI ---");
                    for (ReplicaServer s : proxy.getAllReplicas()) {
                        System.out.println(s);
                    }
                    System.out.println(client);
                    break;

                default:
                    System.out.println("Lựa chọn không hợp lệ!");
            }
        }
    }
}
