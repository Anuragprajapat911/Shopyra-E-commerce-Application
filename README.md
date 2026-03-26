# 🛒 Shopyra E-commerce Backend

## 📌 Overview

Shopyra is a backend system for an e-commerce platform that supports secure user authentication, product management, order processing, payment integration, and email notifications. The application is designed using RESTful architecture and follows clean backend practices.

---

## 🚀 Features

* 🔐 JWT-based Authentication & Role-based Authorization (Admin/User)
* 🛍️ Product Management (Add, Update, Delete, View Products)
* 🛒 Cart Management (Add to Cart, Update Quantity, Remove Items)
* 📦 Order Management (Place Order, Track Orders, Order History)
* 💳 Razorpay Payment Integration for secure transactions
* 📧 Email Notifications for order confirmation and user communication
* 📄 DTO Pattern for clean API response handling
* 📊 Pagination & Sorting for optimized data retrieval
* ⚠️ Global Exception Handling for better error responses
* 🔎 Swagger (OpenAPI) for API documentation and testing

---

## 🛠️ Tech Stack

* **Backend:** Java, Spring Boot
* **Security:** Spring Security, JWT
* **Database:** MySQL
* **ORM:** JPA (Hibernate)
* **Payment:** Razorpay
* **Mail Service:** Spring Mail
* **Build Tool:** Maven
* **API Docs:** Swagger (SpringDoc OpenAPI)
* **Version Control:** Git

---

## ⚙️ Setup Instructions

### 1. Clone the Repository

```bash
git clone https://github.com/your-username/Shopyra-E-commerce-Application.git
cd Shopyra-E-commerce-Application
```

### 2. Configure Environment Variables

Set the following variables in your system or IDE:

* `DB_PASSWORD`
* `RAZORPAY_KEY`
* `EMAIL_PASSWORD`

---

### 3. Configure Database

Update your database URL and username in `application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/shopyra
spring.datasource.username=YOUR_USERNAME
spring.datasource.password=${DB_PASSWORD}
```

---

### 4. Run the Application

```bash
mvn spring-boot:run
```

---

## 🔑 API Highlights

* `POST /auth/register` → Register user
* `POST /auth/login` → Authenticate and receive JWT
* `GET /products` → Fetch all products
* `POST /cart` → Add item to cart
* `POST /orders` → Place order
* `POST /payment/create` → Create Razorpay order

---

## 📂 Project Structure

```
src/main/java/com/shopyra
 ├── controller
 ├── service
 ├── repository
 ├── entity
 ├── dto
 ├── config
 └── security
```

---

## 🔐 Security

* JWT-based authentication
* Role-based access control
* Sensitive data externalized using environment variables

---

## 📌 Future Improvements

* Redis Caching for performance optimization
* Docker containerization
* Admin dashboard analytics
* Order status tracking (Delivered, Shipped, Cancelled)
* Async email processing

---

## 👨‍💻 Author

Anurag Prajapati
Java Backend Developer
