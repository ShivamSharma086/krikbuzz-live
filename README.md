# Krikbuzz Live

**Krikbuzz Live** is a real-time cricket match centre developed using Java and Spring Boot. It provides live scores, ball-by-ball commentary, predictions, fan chat and AI-powered match assistance.

## Key Features

- **Live Scoreboard:** Automatic ball simulation every 3 seconds.
- **WebSocket:** Real-time updates and missed-ball replay.
- **Authentication:** Secure login and signup using JWT.
- **Predictions:** Over-based predictions with points calculation.
- **Leaderboard:** User rankings based on total points.
- **Live Chat:** Real-time messaging with rate limiting.
- **AI Moderation:** Detection of inappropriate messages.
- **AI Commentary:** Ball-by-ball AI-assisted commentary.
- **Ask the Match:** AI-assisted match-related questions.
- **Responsive Design:** Mobile and desktop-friendly interface.
- **Data Persistence:** MySQL database storage.

## Technology Stack

- **Frontend:** HTML, CSS, JavaScript
- **Backend:** Java 21, Spring Boot
- **Database:** MySQL
- **ORM:** Hibernate, Spring Data JPA
- **Security:** Spring Security, JWT, BCrypt
- **Real-time Communication:** WebSocket
- **AI Integration:** Google Gemini API
- **Testing:** JUnit, Mockito, Postman
- **Build Tool:** Maven

## Installation and Setup

- **Step 1:** Clone the GitHub repository.
- **Step 2:** Create a MySQL database named krikbuzz_db.
- **Step 3:** Configure DB_PASSWORD, JWT_SECRET and GEMINI_API_KEY environment variables.
- **Step 4:** Run the application using `.\mvnw.cmd spring-boot:run`.
- **Step 5:** Open http://localhost:8080.
- **Step 6:** Create a match with ID demo using an administrator account.

## Important API Endpoints

- **GET** /api/health
- **POST** /api/auth/signup
- **POST** /api/auth/login
- **GET** /api/matches
- **GET** /api/matches/{id}/balls
- **POST** /api/matches/{id}/predictions
- **GET** /api/matches/{id}/leaderboard
- **POST** /api/matches/{id}/chat
- **POST** /api/matches/{id}/ask
- **POST** /api/matches/{id}/simulate

## WebSocket Communication

- **Endpoint:** ws://localhost:8080/ws?matchId=demo&since=0
- **Live Updates:** Real-time ball events.
- **Reconnection:** Retrieve missed balls using sequence numbers.
- **Broadcasting:** Send updates to connected fans.

## Prediction System

- **Prediction Buckets:** 0-5, 6-10 and 11+ runs.
- **Correct Prediction:** 10 points.
- **Adjacent Prediction:** 3 points.
- **Incorrect Prediction:** 0 points.
- **Restriction:** One prediction per user per over before it starts.

## AI Integration

- **Gemini API:** Commentary, chat moderation and match assistance.
- **Grounded Responses:** Answers based on stored match data.
- **Asynchronous Processing:** Non-blocking AI commentary.
- **Commentary Caching:** Reduces repeated API requests.
- **Fallback Commentary:** Maintains updates during AI failures.

## Testing

- **Unit Testing:** JUnit and Mockito.
- **API Testing:** Postman and MockMvc.
- **Security Testing:** JWT authentication and authorization.
- **Load Testing:** 50 simultaneous WebSocket connections established.
- **Database Testing:** MySQL persistence manually checked.
- **UI Testing:** Responsive frontend manually checked.
- **Verified Tests:** 65 automated tests passed.

## Future Scalability

- **Redis Pub/Sub:** Distributed WebSocket broadcasting.
- **Load Balancing:** Traffic distribution across servers.
- **Horizontal Scaling:** Support for larger concurrent traffic.

## Known Limitations

- AI functionality depends on Gemini API quota.
- Successful live AI responses require further verification.
- Final WebSocket delivery latency requires verification.
- The application currently runs on a single server.

## Author

- **Name:** Shivam Sharma
- **Role:** Java Full Stack Developer
- **GitHub:** [ShivamSharma086](https://github.com/ShivamSharma086)
