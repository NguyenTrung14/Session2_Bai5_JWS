# Phần 1 - Phân tích logic Web Service Thần đèn

## 1. Thiết kế API endpoints

Web Service có 3 endpoint chính tương ứng với 3 loại điều ước. Các endpoint này đều dùng chung một bộ đếm số lượt ước còn lại. Tổng cộng thần đèn chỉ thực hiện tối đa 3 điều ước thành công.

| Điều ước | HTTP Method | Endpoint | Ý nghĩa | Status thành công |
| --- | --- | --- | --- | --- |
| Điều ước 1 | POST | `/api/genie/items` | Tạo một vật phẩm phép thuật mới | `201 Created` |
| Điều ước 2 | PATCH | `/api/genie/items/{id}/status` | Thay đổi trạng thái của vật phẩm phép thuật | `200 OK` |
| Điều ước 3 | GET | `/api/genie/advice` | Nhận một lời khuyên nghề nghiệp ngẫu nhiên từ thần đèn | `200 OK` |
| Xem lịch sử | GET | `/api/genie/history` | Xem lịch sử điều ước đã thực hiện hoặc bị từ chối | `200 OK` |

Endpoint `/api/genie/history` không được tính là một điều ước, vì nó chỉ dùng để tra cứu lịch sử hệ thống.

## 2. Quy tắc dùng HTTP status code

### Điều ước thành công

- `201 Created`: dùng cho `POST /api/genie/items` khi tạo thành công vật phẩm mới.
- `200 OK`: dùng cho các điều ước xử lý thành công nhưng không tạo tài nguyên mới, ví dụ đổi trạng thái vật phẩm hoặc lấy lời khuyên.

### Dữ liệu đầu vào không hợp lệ

Trả về `400 Bad Request` khi client gửi thiếu dữ liệu hoặc dữ liệu sai định dạng.

Ví dụ:

```json
{
  "message": "Tên vật phẩm không được để trống",
  "status": 400,
  "error": "Bad Request"
}
```

Các trường hợp phù hợp với `400 Bad Request`:

- `POST /api/genie/items` thiếu `name`.
- `PATCH /api/genie/items/{id}/status` thiếu `status`.
- `status` không nằm trong nhóm trạng thái được hỗ trợ.

### Điều ước bị từ chối do quy tắc nghiệp vụ

Trả về `403 Forbidden` khi điều ước bị cấm hoặc thần đèn đã hết lượt ước.

Ví dụ hết lượt:

```json
{
  "message": "Thần đèn đã hết lượt ước!",
  "status": 403,
  "error": "Forbidden"
}
```

Ví dụ điều ước bị cấm:

```json
{
  "message": "Điều ước này bị từ chối: thần đèn không thể tạo thêm điều ước hoặc làm bạn giàu ngay lập tức.",
  "status": 403,
  "error": "Forbidden"
}
```

Lý do chọn `403 Forbidden`: request có thể đúng định dạng, nhưng server từ chối thực hiện vì vi phạm quy tắc nghiệp vụ.

### Tài nguyên không tồn tại

Trả về `404 Not Found` khi client muốn thay đổi trạng thái một vật phẩm không tồn tại.

Ví dụ:

```json
{
  "message": "Không tìm thấy vật phẩm phép thuật có id = 99",
  "status": 404,
  "error": "Not Found"
}
```

## 3. Quản lý số lượt ước còn lại

Hệ thống dùng một biến đếm trong bộ nhớ để lưu số điều ước đã được thực hiện thành công.

Quy tắc:

- `MAX_WISHES = 3`.
- Mỗi điều ước thành công làm tăng số lượt đã dùng thêm 1.
- Số lượt còn lại = `MAX_WISHES - usedWishes`.
- Khi `usedWishes >= MAX_WISHES`, mọi yêu cầu điều ước tiếp theo trả về `403 Forbidden`.
- Các request bị từ chối do dữ liệu sai, tài nguyên không tồn tại hoặc điều ước bị cấm không được tính là điều ước thành công, nhưng vẫn được ghi vào lịch sử.

## 4. Lưu trữ và truy xuất lịch sử điều ước

Lịch sử được lưu tạm thời trong bộ nhớ bằng một danh sách `List<WishHistoryEntry>`.

Mỗi bản ghi lịch sử nên có các thông tin:

- `id`: mã lịch sử tự tăng.
- `wishName`: tên loại điều ước.
- `endpoint`: endpoint được gọi.
- `outcome`: `GRANTED` nếu được thực hiện, `REJECTED` nếu bị từ chối.
- `message`: thông báo kết quả hoặc lý do từ chối.
- `requestData`: dữ liệu client gửi lên.
- `remainingWishes`: số lượt ước còn lại sau khi xử lý.
- `createdAt`: thời điểm xử lý request.

Client xem lịch sử bằng:

```http
GET /api/genie/history
```

Response mẫu:

```json
[
  {
    "id": 1,
    "wishName": "CREATE_MAGIC_ITEM",
    "endpoint": "POST /api/genie/items",
    "outcome": "GRANTED",
    "message": "Thần đèn đã tạo vật phẩm phép thuật",
    "remainingWishes": 2,
    "createdAt": "2026-05-15T04:20:00Z"
  },
  {
    "id": 2,
    "wishName": "CREATE_MAGIC_ITEM",
    "endpoint": "POST /api/genie/items",
    "outcome": "REJECTED",
    "message": "Tên vật phẩm không được để trống",
    "remainingWishes": 2,
    "createdAt": "2026-05-15T04:21:00Z"
  }
]
```

## 5. Kịch bản kiểm thử bằng Postman

1. Gửi `POST /api/genie/items` với body hợp lệ, nhận `201 Created`.
2. Gửi `PATCH /api/genie/items/1/status` với body hợp lệ, nhận `200 OK`.
3. Gửi `GET /api/genie/advice`, nhận `200 OK`.
4. Gửi tiếp một điều ước bất kỳ, nhận `403 Forbidden` vì đã hết 3 lượt ước.
5. Khởi động lại server, gửi `POST /api/genie/items` thiếu `name`, nhận `400 Bad Request`.
6. Gửi điều ước chứa nội dung bị cấm như "thêm điều ước" hoặc "giàu ngay", nhận `403 Forbidden`.
7. Gửi `GET /api/genie/history` để kiểm tra cả điều ước thành công và bị từ chối đều được ghi lại.
