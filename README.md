# Client-Centric Consistency Session Proxy Simulator

## (A) Thông tin Trường, Môn học & Sinh viên

| Thông tin | Chi tiết |
| :--- | :--- |
| **Trường / Khoa** | Khoa Công nghệ Thông tin 2 — Học viện Công nghệ Bưu chính Viễn thông - Phân viện Thành phố Hồ Chí Minh |
| **Môn học phần** | `INT1405` — Các Hệ thống Phân tán (Distributed Systems) |
| **Nhóm bài tập** | Nhóm 1 — Bài điểm danh (Attendance Labs) |
| **Chương / Bài giảng** | Lecture 07 — Consistency Models (Slides 37–38) |
| **Sinh viên thực hiện** | **Lê Vũ Hảo** |
| **Mã sinh viên** | `N23DCCN154` |
| **Email trường** | `n23dccn154@student.ptithcm.edu.vn` |
| **Giảng viên hướng dẫn** | TS. Lê Hà Thanh (`lehathanh@ptithcm.edu.vn`) |

---

## (B) Mô tả bài tập, Hướng dẫn cài đặt & Minh chứng thực thi

### 1. Mô tả bài tập theo yêu cầu môn học
Xây dựng tầng trung gian **Session Proxy** đứng giữa ứng dụng Client và cụm 3 máy chủ bản sao (`S1, S2, S3`) nhằm bảo đảm tính nhất quán hướng Client (*Client-Centric Consistency*):
- Theo dõi cặp vector phiên `V_read` và `V_write` cho từng phiên Client độc lập.
- Thực thi **Read-Your-Writes** và **Monotonic Reads** khi Client chuyển đổi qua lại giữa các replica có độ trễ đồng bộ khác nhau.
- Tự động tạm dừng yêu cầu đọc khi phát hiện replica bị trễ (`S_clock < V_write/V_read`), kéo Write Set còn thiếu từ bản sao mới hơn và cập nhật trước khi trả dữ liệu.

**Tiêu chí đánh giá (Rubric):**
- Session Vector Tracking & Validation Logic (40%)
- Monotonic Reads & Read-Your-Writes Enforcement (30%)
- Stale Replica Write-Set Fetching & Recovery (20%)
- Code Documentation & Design Report (10%)

### 2. Cấu trúc thư mục dự án
- `src/consistency/VectorClock.java`, `WriteOperation.java`: Mô hình đồng hồ vector và bản ghi thao tác ghi.
- `src/consistency/ReplicaServer.java`, `ClientSession.java`: Quản lý kho KV bản sao và trạng thái phiên `V_read`/`V_write`.
- `src/consistency/SessionProxy.java`: Logic kiểm định Read-Your-Writes / Monotonic Reads và kéo Write Set bổ sung.
- `src/consistency/ConsistencyTest.java`, `Main.java`: Kiểm thử đơn vị và 4 kịch bản minh họa.
- `run.bat` / `run.ps1`: Script biên dịch và chạy nhanh trên Windows.
- `output/run_output.txt`: Kết quả chạy thực tế.
- `screenshots/demo_output.png`: Ảnh chụp màn hình kết quả.
- `docs/Bao_Cao_Lab7_Consistency_Models.docx`: Báo cáo thiết kế và phân tích mô hình nhất quán.

### 3. Môi trường & Hướng dẫn cài đặt
- **Công nghệ sử dụng:** Java (JDK 11+, không dùng thư viện ngoài).
- **Cài đặt phụ thuộc:**
Yêu cầu Java JDK 11+ (khuyến nghị đặt encoding UTF-8 khi chạy trên Windows).

### 4. Cách thực thi (chạy) chương trình
```bash
# 1. Biên dịch mã nguồn Java
javac -encoding UTF-8 -d bin src/consistency/*.java

# 2. Chạy bộ kiểm thử tự động (4/4 PASS)
java -Dfile.encoding=UTF-8 -ea -cp bin consistency.ConsistencyTest

# 3. Chạy chương trình mô phỏng 4 kịch bản thực nghiệm (khớp Slide 38)
java -Dfile.encoding=UTF-8 -cp bin consistency.Main
```

### 5. Ảnh chụp màn hình kết quả chạy chương trình
![Kết quả chạy chương trình Lab 07](screenshots/demo_output.png)

### 6. Báo cáo thiết kế, Phân tích kỹ thuật & Kết quả kiểm thử
#### 6.1. Cơ chế Session Proxy & Bảo toàn nhất quán hướng Client
- **Theo dõi phiên (`ClientSession`):** Lưu trữ độc lập `V_write` (cập nhật sau mỗi lần ghi thành công) và `V_read` (cập nhật sau mỗi lần đọc).
- **Kiểm định trước khi đọc (`SessionProxy.read`):** Kiểm tra đồng thời `server.getClock() >= client.getVWrite()` (**Read-Your-Writes**) và `server.getClock() >= client.getVRead()` (**Monotonic Reads**). Nếu bản sao đích (`S2` hoặc `S3`) bị chậm, Proxy chặn tạm thời và gọi `fetchAndApplyMissingWrites` để đồng bộ đủ Write Set thiếu rồi kiểm tra lại vector trước khi trả kết quả.
- **Chống ghi đè sai thứ tự nhân quả:** `ReplicaServer.applyWrite` lưu `keyClocks` theo từng khóa để bỏ qua các bản ghi trùng hoặc nhân quả cũ hơn.

#### 6.2. Kết quả kiểm thử (`ConsistencyTest`: 4/4 PASS & `Main`: 4 kịch bản)
- Đạt `4/4` unit tests (`VectorClock`, Read-Your-Writes, Monotonic Reads, Write-Set Catch-up) và đối chứng trực tiếp lỗi `Read-Your-Writes Anomaly` khi bỏ qua Proxy (`S2` trả về `'null'`) so với đọc qua Proxy (`S2` đồng bộ lên `(1, 0, 0)` và trả về đúng dữ liệu).

- Log đầy đủ của lần chạy kiểm thử gần nhất: [`output/run_output.txt`](output/run_output.txt)
- Báo cáo chi tiết định dạng Word đính kèm: [`docs/Bao_Cao_Lab7_Consistency_Models.docx`](docs/Bao_Cao_Lab7_Consistency_Models.docx)
