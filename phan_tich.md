# Phần 1 - Phân tích logic

## 1. Mô tả vấn đề

Theo yêu cầu nghiệp vụ ban đầu, Access Token phải có thời hạn sử dụng là **15 phút** nhằm:

- Đảm bảo tính bảo mật cho hệ thống.
- Hạn chế rủi ro khi Access Token bị đánh cắp.
- Vẫn đảm bảo trải nghiệm người dùng liền mạch trong quá trình sử dụng ứng dụng.

Tuy nhiên, trong thực tế người dùng liên tục bị đăng xuất và phải đăng nhập lại chỉ sau khoảng 30 giây.

---

## 2. Phân tích đoạn code

### Khai báo thời gian hết hạn

```java
private final long ACCESS_TOKEN_EXPIRATION_MS =
        TimeUnit.SECONDS.toMillis(30);
```

Dòng code trên sử dụng `TimeUnit.SECONDS.toMillis(30)` để chuyển đổi 30 giây sang mili giây.

Kết quả:

```text
30 giây = 30.000 ms
```

Do đó giá trị của `ACCESS_TOKEN_EXPIRATION_MS` là:

```java
30000
```

---

### Tạo thời gian hết hạn của Token

```java
Date now = new Date();
Date expiryDate = new Date(
        now.getTime() + ACCESS_TOKEN_EXPIRATION_MS
);
```

Quá trình hoạt động:

1. `now` lưu thời điểm hiện tại.
2. `ACCESS_TOKEN_EXPIRATION_MS` được cộng vào thời gian hiện tại.
3. Giá trị cộng thêm chỉ là `30.000 ms` (30 giây).
4. `expiryDate` được thiết lập bằng thời điểm hiện tại + 30 giây.

Ví dụ:

| Thời điểm tạo token | Thời điểm hết hạn |
|---------------------|-------------------|
| 10:00:00            | 10:00:30          |

---

### Gán thời gian hết hạn vào JWT

```java
return Jwts.builder()
        .

setSubject(username)
        .

setIssuedAt(now)
        .

setExpiration(expiryDate)
        .

signWith(SignatureAlgorithm.HS256, SECRET_KEY)
        .

compact();
```

Trong JWT:

- `setIssuedAt(now)` xác định thời điểm phát hành token.
- `setExpiration(expiryDate)` xác định thời điểm hết hạn token.

Vì `expiryDate` chỉ cách thời điểm phát hành 30 giây nên Access Token chỉ có hiệu lực trong 30 giây.

---

### Kiểm tra token

```java
public boolean validateToken(String token) {
    try {
        Jwts.parser()
                .setSigningKey(SECRET_KEY)
                .parseClaimsJws(token);
        return true;
    } catch (Exception e) {
        return false;
    }
}
```

Khi token hết hạn:

```java
parseClaimsJws(token)
```

sẽ ném ra ngoại lệ (`ExpiredJwtException` hoặc các ngoại lệ liên quan).

Khối `catch` sẽ bắt ngoại lệ và trả về:

```java
false
```

Điều này khiến hệ thống coi token không còn hợp lệ và yêu cầu người dùng đăng nhập lại.

---

## 3. Nguyên nhân gốc rễ

Nguyên nhân không nằm ở cơ chế JWT hay hàm kiểm tra token, mà nằm ở cấu hình thời gian sống của Access Token.

Hiện tại:

```java
TimeUnit.SECONDS.toMillis(30)
```

được cấu hình thành:

```text
30 giây
```

Trong khi yêu cầu nghiệp vụ quy định:

```text
15 phút
```

Tương đương:

```text
15 phút = 900 giây = 900.000 ms
```

Do cấu hình sai đơn vị thời gian nên Access Token hết hạn sớm hơn mong muốn rất nhiều:

```text
Thực tế:     30 giây
Yêu cầu:     15 phút
Chênh lệch:  14 phút 30 giây
```

---

## 4. Ảnh hưởng đến hệ thống

Việc Access Token chỉ tồn tại 30 giây gây ra nhiều tác động tiêu cực:

### Đối với người dùng

- Thường xuyên bị đăng xuất.
- Phải đăng nhập lại liên tục.
- Trải nghiệm sử dụng bị gián đoạn.
- Gây khó chịu khi thao tác trên giỏ hàng hoặc theo dõi đơn hàng.

### Đối với hệ thống

- Tăng số lượng request đăng nhập.
- Tăng tải cho Authentication Service.
- Gia tăng lượng token được tạo mới.
- Làm giảm hiệu năng tổng thể của hệ thống.

---

## 5. Kết luận

Người dùng phải đăng nhập lại chỉ sau 30 giây vì biến `ACCESS_TOKEN_EXPIRATION_MS` được cấu hình sai:

```java
TimeUnit.SECONDS.toMillis(30)
```

Thay vì thiết lập thời hạn 15 phút theo yêu cầu nghiệp vụ. Kết quả là JWT được tạo với thời gian hết hạn chỉ 30 giây,
khiến phương thức `validateToken()` nhanh chóng đánh dấu token là không hợp lệ và buộc người dùng phải xác thực lại. Để
đáp ứng đúng yêu cầu nghiệp vụ, giá trị này cần được thay đổi thành thời gian tương đương 15 phút.