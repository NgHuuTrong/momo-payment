# Design Decisions & Assumptions
## Bill Payment System

## 1. Introduction

Đây là một cách để giải quyết các yêu cầu nghiệp vụ trong bài toán Bill Payment System, cùng với những assumptions và design decision được đưa ra trong quá trình phân tích

Do đề bài chỉ mô tả các chức năng ở mức high-level, một số hành vi của service chưa được xác định cụ thể. Vì vậy, các decisions dưới đây được đưa ra nhằm làm rõ scope và behaviour của từng chức năng, thiết kế đơn giản trong giới hạn thời gian nhưng đảm bảo khả năng mở rộng trong dự án thực tế.

Vì là hệ thống payment nên ưu tiên hàng đầu là tính chính xác của nghiệp vụ thanh toán và tính toàn vẹn dữ liệu

---

## 2. Requirement Analysis & Design Decisions

### Requirement 1 – Add funds to customer account

**Assumptions & Design Decisions**

1. Mỗi khách hàng chỉ sở hữu một Wallet

2. Số tiền được biểu diễn bằng kiểu số nguyên `long` (và là nguyên dương). Vì hệ thống sử dụng theo đơn vị VND nên dùng `long` sẽ tránh được sai số floating-point khi thực hiện các phép tính, nếu như USD vấn có thể quy đổi ra cent (10.55$ -> 1055 cents) và vẫn đảm bảo nó luôn là số nguyên

4. Không sử dụng `BigDecimal` vì phạm vi hiện tại không yêu cầu xử lý các giá trị tiền tệ có phần thập phân

5. Số tiền nạp phải lớn hơn 0

6. Mỗi lần nạp tiền thành công phải tạo một transaction tương ứng để phục vụ việc tra cứu lịch sử

---

### Requirement 2 – Create, delete, update, view and search bills

**Assumptions & Design Decisions**

#### Bill identification

1. Mỗi Bill có một ID duy nhất do hệ thống tự động sinh và quản lý, khách hàng không cần phải aware về field này, thay vào đó KH sẽ note lại name cho từng bill


2. Hai hóa đơn có thể có cùng name, provider hoặc description. Tính duy nhất chỉ được đảm bảo thông qua ID

#### Bill information

Một Bill bao gồm các thông tin chính:

- ID: Định danh duy nhất
- Name: Tên do khách hàng đặt
- Provider: Nhà cung cấp dịch vụ
- Description: Mô tả bổ sung
- Amount: Số tiền cần thanh toán
- Due date: Ngày đến hạn
- Status: Trạng thái hiện tại của hóa đơn

#### Search behavior

Hệ thống hỗ trợ tìm kiếm dựa trên các thuộc tính: ID, Name, Provider, Description, Amount, Status

Đối với các trường văn bản như name, provider và description, tìm kiếm sử dụng partial matching và không phân biệt chữ hoa, chữ thường

Đối với amount, hỗ trợ tìm kiếm theo giá trị chính xác

Khi người dùng cung cấp nhiều điều kiện tìm kiếm, các điều kiện được kết hợp bằng AND. Những điều kiện không được cung cấp sẽ không tham gia vào quá trình lọc

#### Bill lifecycle and modification

1. Bill đã thanh toán không được phép update hoặc delete

2. Bill đang PENDING có thể được update hoặc cancel
3. Bill đã bị CANCEL không thể được thanh toán hoặc chỉnh sửa lại

4. Bill đã thanh toán hoặc đã bị cancel được giữ lại để phục vụ việc tra cứu và bảo toàn lịch sử

5. Tên hóa đơn không bắt buộc phải duy nhất

#### Due date validation

Hệ thống cho phép tạo Bill có due date nằm trong quá khứ

Lý do là một khách hàng có thể nhận được hóa đơn đã quá hạn nhưng vẫn cần thêm hóa đơn vào hệ thống để theo dõi và thanh toán

---

### Requirement 3 – Pay a valid bill using available funds

**Assumptions & Design Decisions**

Một Bill chỉ có thể được thanh toán khi:

1. Bill tồn tại, thuộc về KH đang thực hiện thao tác

2. Bill đang ở trạng thái PENDING

3. Wallet có đủ số dư để thanh toán (và amount của bill đó phải là số nguyên dương)

Nếu bất kỳ điều kiện nào không được đáp ứng, payment phải thất bại mà không làm thay đổi dữ liệu tài chính. (all-or-nothing)

Đối với một payment thành công, hệ thống phải đảm bảo:

- Wallet balance được giảm đúng bằng số tiền hóa đơn
- Bill chuyển sang trạng thái PAID
- Một Transaction loại PAYMENT được tạo ra
- Transaction ghi nhận số dư trước và sau khi thanh toán

**Data consistency**

Ví dụ, hệ thống không được phép trừ tiền thành công nhưng Bill vẫn giữ trạng thái chưa thanh toán hoặc không có transaction tương ứng

Để đảm bảo điều này, hệ thống thực hiện kiểm tra toàn bộ điều kiện trước khi thay đổi dữ liệu. Sau đó, các thay đổi liên quan được điều phối như một payment operation thống nhất

---

### Requirement 4 – Pay multiple bills with due-date priority

**Context**

Khách hàng có thể thanh toán nhiều hóa đơn và hệ thống cần ưu tiên những hóa đơn có ngày đến hạn sớm hơn

Tuy nhiên, cách thức kích hoạt việc thanh toán nhiều hóa đơn chưa được xác định rõ trong đề bài

**Thinking**

Có thể hiểu yêu cầu này theo ba cách:

1. Khách hàng chủ động lựa chọn nhiều hóa đơn trên UI (app) và thanh toán chúng trong một lần

2. Khách hàng yêu cầu hệ thống tự động thanh toán tất cả hóa đơn chưa thanh toán

3. Khách hàng cấu hình để hệ thống tự động thanh toán các hóa đơn theo một lịch định trước

Ba cách hiểu này tương ứng với ba tình huống sử dụng thực tế khác nhau và có mối liên hệ với Requirement 6 và Requirement 7

Vì vậy, hệ thống hỗ trợ cả ba cách thức thay vì giới hạn chức năng vào một cách hiểu duy nhất

**Assumptions & Design Decisions**

#### User-selected batch payment

Khách hàng có thể cung cấp danh sách các Bill ID muốn thanh toán trong cùng một yêu cầu

Hệ thống sẽ:

1. Xác định các hóa đơn được lựa chọn
2. Sắp xếp chúng theo due date tăng dần
3. Thực hiện thanh toán theo thứ tự ưu tiên
4. Trả về kết quả riêng cho từng hóa đơn

#### Automatic payment of all unpaid bills

Khách hàng có thể yêu cầu hệ thống thanh toán tất cả các hóa đơn đang ở trạng thái PENDING

Trong trường hợp này, hệ thống tự xác định danh sách hóa đơn cần xử lý và áp dụng cùng quy tắc sắp xếp theo due date

#### Insufficient balance

Hệ thống áp dụng cơ chế partial success

Nếu số dư không đủ để thanh toán một hóa đơn, hóa đơn đó được đánh dấu thanh toán thất bại và hệ thống tiếp tục xử lý các hóa đơn còn lại

Ví dụ:

- Wallet balance: 350.000 VND
- Bill A: 100.000 VND, due date 25/12
- Bill B: 200.000 VND, due date 20/12
- Bill C: 150.000 VND, due date 22/12

Thứ tự thanh toán:

Bill B: Thành công -> Bill C: Thành công
-> Bill A: Thất bại do không đủ số dư

Kết quả cuối cùng:

- Hai hóa đơn được thanh toán thành công
- Một hóa đơn vẫn ở trạng thái PENDING
- Wallet balance bằng 0
- Chỉ hai successful payment transactions được tạo

---

### Requirement 5 – Track bill due dates

**Context**

Khách hàng cần theo dõi các ngày đến hạn để chủ động thanh toán hóa đơn đúng thời gian

Một vấn đề cần giải quyết là trạng thái nghiệp vụ của Bill và tình trạng ngày đến hạn không nên bị trộn lẫn với nhau

**Assumptions & Design Decisions**

#### Bill lifecycle status

Hệ thống sử dụng ba trạng thái:PENDING, PAID, CANCELLED

PAID và CANCELLED là các trạng thái kết thúc, không thể quay lại PENDING

#### Due-date condition

Due-date condition được xác định dựa trên due date, trạng thái Bill và ngày hiện tại:

- UPCOMING: Bill đang PENDING và due date nằm trong tương lai
- DUE TODAY: Bill đang PENDING và due date là ngày hiện tại
- OVERDUE: Bill đang PENDING và due date đã qua

Đối với Bill có trạng thái PAID hoặc CANCELLED, due-date condition không được sử dụng để xác định trạng thái thanh toán

---

### Requirement 6 – Pay multiple and/or different bills at the same time

Requirement này có phần giao thoa với Requirement 4

Trong thiết kế, Requirement 6 được hiểu là khả năng xử lý nhiều hóa đơn trong một payment request, đặc biệt là trường hợp khách hàng chủ động lựa chọn nhiều hóa đơn để thanh toán

**Assumptions & Design Decisions**

1. Khách hàng có thể chọn nhiều Bill ID trong cùng một payment request
2. Các hóa đơn có thể thuộc nhiều nhà cung cấp khác nhau
3. Mỗi hóa đơn được xử lý như một payment riêng biệt về mặt nghiệp vụ
4. Một batch request có thể tạo ra nhiều payment transactions
5. Hệ thống áp dụng cùng quy tắc ưu tiên due date như Requirement 4
6. Hệ thống sử dụng partial success thay vì all-or-nothing transaction cho toàn bộ batch

---

### Requirement 7 – Scheduled bill payment

**Context**

Khách hàng có thể cấu hình trước thời điểm thanh toán để hệ thống tự động thực hiện payment mà không cần khách hàng chủ động thao tác tại thời điểm đó

Trong phạm vi phiên bản hiện tại, hệ thống hỗ trợ one-time scheduled payment, trong đó mỗi schedule liên kết với một Bill cụ thể và một thời điểm thực hiện xác định

Không triển khai recurring schedule hoặc một background scheduler thực sự

**Assumptions & Design Decisions**

#### Schedule lifecycle

Một PaymentSchedule có bốn trạng thái:

- ACTIVE: Lịch đang chờ được thực hiện
- COMPLETED: Lịch đã hoàn thành
- CANCELLED: Lịch bị người dùng hủy hoặc bị hủy do Bill không còn hợp lệ
- FAILED: Lịch đã được thực hiện nhưng payment thất bại

#### Schedule creation

1. Chỉ cho phép tạo schedule cho Bill đang ở trạng thái PENDING
2. Scheduled execution time phải nằm trong tương lai tại thời điểm tạo
3. Một Bill chỉ được có tối đa một ACTIVE schedule
4. Nếu muốn thay đổi thời gian, khách hàng cần hủy schedule hiện tại rồi tạo schedule mới

#### Manual payment before scheduled execution

Nếu khách hàng thanh toán Bill thủ công trước thời điểm schedule được thực hiện:

1. Payment được xử lý bình thường
2. Bill chuyển sang PAID
3. Schedule ACTIVE tương ứng chuyển sang COMPLETED
4. Schedule không được thực hiện lại khi tới thời điểm đã cấu hình

Lý do: Mục tiêu của schedule đã được hoàn thành, vì vậy không cần thực hiện thêm payment

#### Insufficient balance at scheduled execution

Nếu Wallet không đủ tiền khi schedule được thực hiện:

1. Payment thất bại
2. Bill tiếp tục giữ trạng thái PENDING
3. Wallet balance không thay đổi
4. Schedule chuyển sang FAILED
5. Không tự động retry

Khách hàng có thể nạp tiền và thực hiện thanh toán thủ công hoặc tạo một schedule mới

#### User cancels schedule

Nếu khách hàng chủ động hủy schedule:

- Schedule chuyển sang CANCELLED
- Bill vẫn giữ trạng thái PENDING
- Không thực hiện payment
- Không tạo payment transaction

Hủy schedule không đồng nghĩa với hủy Bill

#### Bill is cancelled

Nếu Bill bị hủy trong khi vẫn có ACTIVE schedule:

- Bill chuyển sang CANCELLED
- Các ACTIVE schedules liên quan chuyển sang CANCELLED

#### Schedule execution

Do hệ thống sử dụng in-memory storage và không triển khai background scheduler, scheduled payments được kích hoạt thông qua một command

Khi command được thực hiện, hệ thống tìm tất cả ACTIVE schedules có scheduled execution time nhỏ hơn hoặc bằng thời điểm hiện tại và xử lý chúng

---

### Requirement 8 – Transaction history

**Assumptions & Design Decisions**

Hệ thống hỗ trợ hai loại transaction:

- DEPOSIT: Nạp tiền vào Wallet
- PAYMENT: Thanh toán hóa đơn

Mỗi transaction bao gồm:

- ID: Định danh giao dịch
- Type: Loại giao dịch
- Amount: Số tiền giao dịch
- Balance before: Số dư trước giao dịch
- Balance after: Số dư sau giao dịch
- Timestamp: Thời điểm giao dịch
- Reference ID: Định danh đối tượng liên quan, chẳng hạn Bill ID đối với payment

Các quy tắc:

1. Transaction chỉ được tạo khi hoạt động tài chính thành công
2. Payment thất bại không tạo successful payment transaction
3. Transaction là immutable, không được update hoặc delete
4. Một successful payment tương ứng với một PAYMENT transaction
5. Một batch payment thành công nhiều hóa đơn sẽ tạo một transaction riêng cho mỗi hóa đơn được thanh toán thành công

---

## 3. General Technical Assumptions

Ngoài những quyết định liên quan trực tiếp đến từng requirement, hệ thống sử dụng các giả định kỹ thuật sau:

### 3.1. Data storage

- Sử dụng in-memory repositories
- Không yêu cầu dữ liệu tồn tại sau khi application kết thúc
- Repository chịu trách nhiệm quản lý dữ liệu và cung cấp các thao tác truy xuất cần thiết
- Business logic không phụ thuộc trực tiếp vào cách lưu trữ dữ liệu

### 3.2. Architecture

Hệ thống sử dụng layered architecture với các thành phần chính:

- Domain: Chứa domain models, enums và business rules cốt lõi
- Repository: Chịu trách nhiệm lưu trữ và truy xuất dữ liệu
- Service: Điều phối các nghiệp vụ của hệ thống
- CLI: Tiếp nhận command, xử lý input và hiển thị kết quả

### 3.3. Error handling

- Sử dụng exception phù hợp với từng loại lỗi nghiệp vụ
- Các lỗi input từ người dùng không được làm crash application
- Một command thất bại không ảnh hưởng đến khả năng thực hiện các command tiếp theo
- Thông báo lỗi cần mô tả rõ nguyên nhân thất bại

---

## 4. Summary

Mục tiêu không phải là xây dựng một hệ thống payment production-ready trong bốn giờ, mà là tạo ra một solution hoạt động được, có thiết kế hợp lý và thể hiện rõ cách phân tích, đưa ra quyết định cũng như giải quyết các vấn đề nghiệp vụ trong quá trình phát triển phần mềm.

## 5. Finalized assumptions
1. Delete Bill: Bill PENDING được phép xóa.
2. Delete Bill có schedule: Nếu Bill có ACTIVE schedule, xóa Bill và các schedule ACTIVE liên quan. UI cần popup xác nhận trước khi xóa.
3. Duplicate ID trong batch: Bỏ qua các Bill ID trùng nhau, chỉ xử lý một lần theo lần xuất hiện đầu tiên.
4. Invalid Bill trong batch: Trả về kết quả thất bại riêng cho Bill đó và tiếp tục xử lý các Bill còn lại.
5. Batch payment: Sử dụng Partial Success. Bill thành công không bị rollback vì Bill khác thất bại.
6. Due date trùng nhau
7. Scheduled payment: Mỗi schedule chỉ được thực thi tối đa một lần.
8. Timezone: Sử dụng timezone mặc định của hệ thống, không hỗ trợ cấu hình timezone riêng.



## 6. Cách sử dụng app

## Requirements

- JDK 17+
- Maven 3.8+

## Build

Tại thư mục gốc của project, chạy:

```bash
mvn clean compile
```
## Run

```bash
java -cp target/classes com.billpayment.Main
```

Hoặc chạy `Main.main()` trực tiếp từ IDE (ví dụ IntelliJ IDEA).

## How to Use

Khi ứng dụng khởi động, sử dụng các lựa chọn trong menu:

1. **Wallet**: xem số dư và nạp tiền vào ví.
2. **Bill Management**: tạo, xem, tìm kiếm, cập nhật, hủy hoặc xóa hóa đơn.
3. **Payment**: thanh toán một hóa đơn, các hóa đơn được chọn hoặc tất cả hóa đơn đang chờ thanh toán.
4. **Payment Schedule**: tạo, xem, hủy và chạy các lịch thanh toán đến hạn.
5. **Transaction History**: xem lịch sử nạp tiền và thanh toán.
0. **Exit**: thoát ứng dụng.

### Notes

- Hãy nạp tiền vào ví trước khi thanh toán hóa đơn.
- Khi nhập ngày giờ, sử dụng định dạng `yyyy-MM-dd HH:mm`, ví dụ `2026-12-25 18:30`.
- Lịch thanh toán không tự chạy nền. Chọn chức năng chạy lịch đến hạn trong menu **Payment Schedule** để thực thi.
- Dữ liệu hiện được lưu trong bộ nhớ và sẽ mất khi ứng dụng kết thúc.

## Run Tests

Chạy toàn bộ unit tests:

```bash
mvn test
```
