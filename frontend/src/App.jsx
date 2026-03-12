// Простий роутер додатка: маршрути для логіну, реєстрації та сторінки маршрутів
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import Login from './pages/Login';
import Register from './pages/Register';
import Paths from './pages/Paths';
import '../styles/App.css';

function App() {
  return (
    <Router>
      {/* Основна секція маршрутів: перенаправлення на /login та сторінки */}
      <Routes>
        <Route path="/" element={<Navigate to="/login" />} />
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/paths" element={<Paths />} />
      </Routes>
    </Router>
  );
}

export default App;
