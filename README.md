# SMETS – Subscription Management System

A web-based application designed to help users manage, monitor, and track their recurring subscriptions in one place.

## About the Project

SMETS (Subscription Management System) helps users maintain their subscriptions, monitor recurring expenses, track renewal dates, and understand their spending patterns through an interactive dashboard.

The project aims to simplify subscription management and improve visibility into recurring payments.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java | Backend programming |
| JSP | Dynamic web pages |
| Java Servlets | Request handling and business logic |
| JDBC | Database connectivity |
| MySQL | Database management |
| Apache Tomcat | Web application server |
| HTML5 & CSS3 | Frontend structure and styling |
| JavaScript | Client-side functionality |
| Chart.js | Dashboard visualizations |

## Key Features

- User registration and login.
- Personalized dashboard.
- Add and manage subscriptions.
- Activate and deactivate subscriptions.
- Track subscription prices and renewal dates.
- View total and active subscription counts.
- Monthly and yearly spending by category.
- Monthly spending trend visualization.
- Subscription search and management interface.

## Dashboard Analytics

The dashboard provides three visualizations:

1. Monthly Spend by Category – displays monthly subscription expenditure by category.
2. Yearly Spend by Category – displays yearly subscription expenditure by category.
3. Monthly Spending Trend – visualizes subscription expenditure across the months.

Charts are implemented using Chart.js and dynamically populated using data retrieved from the database.

## Application Architecture

The application follows a Java web application architecture:

- **Frontend:** JSP, HTML, CSS and JavaScript.
- **Backend:** Java Servlets.
- **Database Connectivity:** JDBC.
- **Database:** MySQL.

### Application Workflow

1. User interacts with the JSP interface.
2. HTTP requests are sent to the corresponding Servlet.
3. Servlet processes the request.
4. JDBC communicates with the MySQL database.
5. Database returns the required records.
6. Servlet forwards the data to JSP using request attributes.
7. JSP dynamically displays the information to the user.

## Project Structure

```text
SubscriptionManagementSystem/
│
├── admin/
├── css/
├── images/
├── WEB-INF/
│
├── login.jsp
├── register.jsp
├── dashboard.jsp
├── subscriptions.jsp
├── addSubscription.jsp
├── manageSubscription.jsp
├── reminders.jsp
│
└── README.md
```

*Note: The structure above highlights the main application files. Actual project contents may include additional Java classes and configuration files.*

## Running the Project

### Prerequisites

- JDK
- Apache Tomcat
- MySQL Server
- MySQL JDBC Driver
- Visual Studio Code or Eclipse

### Setup

1. Clone the repository.
2. Open the project in your Java IDE.
3. Configure the MySQL database connection.
4. Create and configure the required database tables.
5. Configure Apache Tomcat.
6. Deploy the application.
7. Start the Tomcat server.
8. Open the application in your browser.

## Learning Outcomes

Through this project, I gained practical experience in:

- Java web application development.
- Servlet-based request and response handling.
- JSP integration with Java backend logic.
- JDBC and MySQL database operations.
- SQL queries and database management.
- Dynamic dashboard development.
- Data visualization using Chart.js.
- Debugging and testing web applications.

## Project Status

Academic project – Development and enhancement ongoing.

---

**Developed as a Subscription Management System (SMETS).**