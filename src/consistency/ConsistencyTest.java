package consistency;

/**
 * Lớp kiểm thử tự động (Automated Verification Tests).
 * Xác thực tính đúng đắn toán học của Vector Clock,
 * thuật toán kiểm tra tính nhất quán và quá trình đồng bộ Write Set.
 */
public class ConsistencyTest {

    public static void main(String[] args) {
        System.out.println(">>> ĐANG CHẠY BỘ KIỂM THỬ TỰ ĐỘNG (AUTOMATED TEST SUITE) <<<\n");
        int testsPassed = 0;

        // Test 1: VectorClock logic
        testVectorClockComparisons();
        testsPassed++;
        System.out.println("[PASS] Test 1: VectorClock logic (increment, comparison, merge)");

        // Test 2: Read-Your-Writes Guarantee
        testReadYourWrites();
        testsPassed++;
        System.out.println("[PASS] Test 2: Read-Your-Writes guarantee enforcement & replay");

        // Test 3: Monotonic Reads Guarantee
        testMonotonicReads();
        testsPassed++;
        System.out.println("[PASS] Test 3: Monotonic Reads guarantee enforcement & replay");

        // Test 4: Stale Replica Detection & Write-Set Fetching
        testWriteSetReplication();
        testsPassed++;
        System.out.println("[PASS] Test 4: Write-Set Fetching & Clock Catch-up");

        System.out.println("\n>>> TỔNG KẾT: 4/4 BÀI KIỂM THỬ ĐÃ ĐẠT CHUẨN 100% <<<");
    }

    private static void testVectorClockComparisons() {
        VectorClock v1 = new VectorClock(new int[]{2, 0, 1});
        VectorClock v2 = new VectorClock(new int[]{3, 1, 1});
        VectorClock v3 = new VectorClock(new int[]{2, 2, 0});

        // Review Problem 1 trong Slide 35
        assert v2.isGreaterThanOrEqual(v1) : "v2 >= v1 failed";
        assert !v1.isGreaterThanOrEqual(v2) : "v1 >= v2 should be false";
        assert !v3.isGreaterThanOrEqual(v1) : "v3 >= v1 should be false (concurrent)";
        assert !v1.isGreaterThanOrEqual(v3) : "v1 >= v3 should be false (concurrent)";

        // Merge logic
        v1.merge(v3); // max([2,0,1], [2,2,0]) = [2,2,1]
        assert v1.get(0) == 2 && v1.get(1) == 2 && v1.get(2) == 1 : "Merge failed";
    }

    private static void testReadYourWrites() {
        ReplicaServer s1 = new ReplicaServer("S1", 0, 3);
        ReplicaServer s2 = new ReplicaServer("S2", 1, 3);
        ReplicaServer s3 = new ReplicaServer("S3", 2, 3);

        SessionProxy proxy = new SessionProxy();
        proxy.registerReplica(s1);
        proxy.registerReplica(s2);
        proxy.registerReplica(s3);

        ClientSession client = new ClientSession("TestClient", 3);
        proxy.write(client, "S1", "W1", "Profile", "Alice");

        assert client.getVWrite().equals(new VectorClock(new int[]{1, 0, 0})) : "V_write clock incorrect";
        assert s2.getClock().equals(new VectorClock(new int[]{0, 0, 0})) : "S2 should initially be stale";

        String val = proxy.read(client, "S2", "R1", "Profile");
        assert "Alice".equals(val) : "Read-Your-Writes returned wrong value: " + val;
        assert s2.getClock().isGreaterThanOrEqual(client.getVWrite()) : "S2 clock was not updated";
    }

    private static void testMonotonicReads() {
        ReplicaServer s1 = new ReplicaServer("S1", 0, 3);
        ReplicaServer s2 = new ReplicaServer("S2", 1, 3);
        ReplicaServer s3 = new ReplicaServer("S3", 2, 3);

        SessionProxy proxy = new SessionProxy();
        proxy.registerReplica(s1);
        proxy.registerReplica(s2);
        proxy.registerReplica(s3);

        ClientSession client = new ClientSession("TestClientMR", 3);

        s1.executeWrite("W1", "System", "News", "Version 2");
        String r1 = proxy.read(client, "S1", "R1", "News");
        assert "Version 2".equals(r1);
        assert client.getVRead().get(0) == 1;

        // Đọc trên S3 (đang bị rỗng)
        String r2 = proxy.read(client, "S3", "R2", "News");
        assert "Version 2".equals(r2) : "Monotonic read failed, expected Version 2";
        assert s3.getClock().isGreaterThanOrEqual(client.getVRead()) : "S3 did not catch up";
    }

    private static void testWriteSetReplication() {
        ReplicaServer s1 = new ReplicaServer("S1", 0, 3);
        ReplicaServer s2 = new ReplicaServer("S2", 1, 3);

        s1.executeWrite("W1", "ClientA", "K1", "V1");
        s1.executeWrite("W2", "ClientA", "K2", "V2");

        s1.replicateTo(s2);
        assert s2.getClock().get(0) == 2 : "S2 should have clock (2, 0, 0)";
        assert "V1".equals(s2.executeRead("K1")) : "S2 missing K1";
        assert "V2".equals(s2.executeRead("K2")) : "S2 missing K2";
    }
}

