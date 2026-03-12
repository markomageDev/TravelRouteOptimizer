# Tourist Route Planner

**Author:** Marko Kucheriavyi

---

## Overview

Tourist Route Planner is a full-stack web application that solves the **route optimization problem** for tourists who want to visit multiple destinations. Given a list of locations, the system calculates the **shortest route** that visits all destinations, minimizing total travel time or distance.

## The Problem

When planning a trip with multiple destinations, travelers face a common challenge: **in what order should I visit these places to minimize travel time?** This is a variant of the classic **Traveling Salesman Problem (TSP)** - a well-known computational problem in optimization.

For example, if you want to visit 5 tourist attractions in a city, there are 120 possible routes (5! = 120). The Tourist Route Planner automatically finds the most efficient route so you don't have to.

## How It Works

1. **Add Locations** - Users input the destinations they want to visit (addresses, landmarks, or coordinates)
2. **Choose Travel Mode** - Select the mode of transportation: driving, walking, or cycling
3. **Optimize Route** - The system calculates the optimal visiting order using:
   - Real-world distance and duration data from **OpenRouteService API**
   - A **nearest neighbor heuristic algorithm** that efficiently finds near-optimal routes
4. **View Results** - Get the optimized route with:
   - Order of locations to visit
   - Total distance (in meters)
   - Total travel time (in seconds)
   - Detailed segments between each pair of locations

## Key Features

### Backend (Spring Boot + Java)
- **RESTful API** with full CRUD operations for locations and routes
- **JWT-based authentication** for secure user sessions
- **Route optimization service** implementing nearest neighbor algorithm
- **Integration with OpenRouteService API** for real-world distance/duration matrices
- **MySQL database** with Flyway migrations for data persistence
- **User management** - each user has their own saved routes and locations

### Frontend (React + Vite)
- **Modern single-page application** with responsive UI
- **Interactive route planning** interface
- **User authentication** (register, login)
- **Route visualization** showing optimized paths
- **Location management** - add, edit, delete destinations

### Architecture
- **Full-stack application** with clear separation of concerns
- **Reactive programming** using Spring WebFlux for non-blocking API calls
- **MapStruct** for DTO-Entity mapping
- **Lombok** for reducing boilerplate code
- **Bean Validation** for input validation

## Technologies

### Backend
- Java 21
- Spring Boot 3.5.7
- Spring Security (JWT authentication)
- Spring Data JPA
- Spring WebFlux (for external API calls)
- MySQL 8.0+
- Flyway (database migrations)
- MapStruct (object mapping)
- Lombok

### Frontend
- React 18
- Vite (build tool)
- JavaScript (ES6+)
- CSS3

### External Services
- **OpenRouteService API** - Provides geocoding and distance matrix calculations based on real-world road networks

## Algorithm

The application uses a **greedy nearest neighbor heuristic** to solve the route optimization problem:

1. Start from a given location
2. Repeatedly visit the nearest unvisited location
3. Test multiple starting points to find the best overall route
4. Return the order of locations that minimizes total travel time

This approach is efficient (O(n³) time complexity for n locations) and produces near-optimal solutions for typical tourist itineraries (5-20 destinations).

## Use Cases

- **City Tourism** - Plan the most efficient route to visit museums, landmarks, and attractions
- **Road Trips** - Optimize multi-city itineraries to minimize driving time
- **Business Travel** - Schedule client visits or meetings in optimal order
- **Food Tours** - Visit multiple restaurants or cafes efficiently
- **Photography Routes** - Plan optimal routes for visiting scenic spots

## Project Structure

```
TouristRoutePlanner/
├── src/main/java/              # Backend source code
│   ├── controllers/            # REST API endpoints
│   ├── services/               # Business logic (optimization, user management)
│   ├── repositories/           # Data access layer
│   ├── models/                 # JPA entities
│   ├── dtos/                   # Data transfer objects
│   ├── security/               # JWT authentication & authorization
│   ├── client/                 # OpenRouteService API client
│   └── config/                 # Application configuration
├── src/main/resources/
│   ├── application.yaml        # Spring Boot configuration
│   └── db/migration/           # Flyway database migrations
├── frontend/                   # React frontend application
│   ├── src/
│   │   ├── pages/              # Page components (Login, Register, Paths)
│   │   └── App.jsx             # Main app component
│   └── styles/                 # CSS stylesheets
├── build.gradle                # Gradle build configuration
└── README.md                   # This file
```

## License

This project was created as an educational project.

---

**Note:** This application requires API keys from OpenRouteService to function. The free tier provides 2,000 requests per day, which is sufficient for typical usage.
