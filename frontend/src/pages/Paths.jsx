// Сторінка керування маршрутами: список, створення, додавання локацій, оптимізація
import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import '../../styles/Paths.css';

function Paths() {
  // Локальні стани компоненту
  const [routes, setRoutes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const navigate = useNavigate();
  const username = localStorage.getItem('username');

  // Стани для створення нового маршруту
  const [newRouteName, setNewRouteName] = useState('');
  const [newRouteTravelMode, setNewRouteTravelMode] = useState('WALKING');
  const [creating, setCreating] = useState(false);

  // Стани для взаємодії з існуючими маршрутами
  const [expandedRoute, setExpandedRoute] = useState(null);
  const [newLocationAddress, setNewLocationAddress] = useState('');
  const [newLocationLocality, setNewLocationLocality] = useState('');
  const [newLocationCountry, setNewLocationCountry] = useState('');
  const [searchHotels, setSearchHotels] = useState(false);
  const [addingLocation, setAddingLocation] = useState(false);
  const [optimizing, setOptimizing] = useState(false);
  const [deletingPath, setDeletingPath] = useState(null);

  // Ефект завантаження: перевірка авторизації та початкове завантаження маршрутів
  useEffect(() => {
    const token = localStorage.getItem('token');
    if (!token) {
      navigate('/login');
      return;
    }
    fetchRoutes();
  }, [navigate]);

  // Завантаження списку маршрутів з бекенду
  const fetchRoutes = async () => {
    setLoading(true);
    setError('');
    const token = localStorage.getItem('token');

    try {
      const response = await fetch('http://localhost:8080/paths', {
        headers: { 'Authorization': `Bearer ${token}` },
      });

      if (!response.ok) throw new Error('Failed to fetch routes');

      const routes = await response.json();

      // Routes now come in unified format with isOptimized flag
      // No need to fetch location sets separately
      setRoutes(routes);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  // Обробник створення нового LocationSet (чернетки маршруту)
  const handleCreateRoute = async (e) => {
    e.preventDefault();
    if (!newRouteName.trim()) return;

    setError('');
    setCreating(true);
    const token = localStorage.getItem('token');

    try {
      const response = await fetch('http://localhost:8080/paths', {
        method: 'POST',
        headers: {
          'Authorization': `Bearer ${token}`,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          name: newRouteName,
          travelMode: newRouteTravelMode,
        }),
      });

      if (!response.ok) {
        const errText = await response.text();
        throw new Error(errText || 'Failed to create route');
      }

      const locationSet = await response.json();

      // Додаємо новий чернетковий маршрут у стан
      setRoutes(prev => [{
        id: locationSet.id,
        name: locationSet.name,
        travelMode: newRouteTravelMode,
        isOptimized: false,
        locations: [],
        segments: null,
        totalDistanceMeters: null,
        totalDurationSeconds: null,
        hotels: null
      }, ...prev]);

      setNewRouteName('');
      setExpandedRoute(locationSet.id);
    } catch (err) {
      setError(err.message);
    } finally {
      setCreating(false);
    }
  };

  // Обробник додавання локації до маршруту (opt або draft)
  const handleAddLocation = async (routeId, locationSetId) => {
    if (!newLocationAddress.trim() || !newLocationLocality.trim() || !newLocationCountry.trim()) {
      setError('Please fill in all address fields (street address, city, country)');
      return;
    }

    setError('');
    setAddingLocation(true);
    const token = localStorage.getItem('token');

    // Use locationSetId if available (for optimized routes), otherwise use routeId (for unoptimized)
    const targetId = locationSetId || routeId;

    try {
      const response = await fetch(`http://localhost:8080/paths/${targetId}/locations`, {
        method: 'POST',
        headers: {
          'Authorization': `Bearer ${token}`,
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          address: newLocationAddress,
          locality: newLocationLocality,
          country: newLocationCountry,
          searchHotels: searchHotels
        }),
      });

      if (!response.ok) {
        const errorText = await response.text();
        throw new Error(errorText || 'Failed to add location');
      }

      const locationSet = await response.json();

      // IMPORTANT: When adding a location to an optimized route:
      // Backend deletes the optimized Path and returns the LocationSet
      // Frontend should replace the optimized route with a draft route
      setRoutes(prev => prev.map(route => {
        // If this was an optimized route (has locationSetId matching targetId)
        if (route.isOptimized && route.locationSetId === targetId) {
          // Replace with draft route (LocationSet)
          return {
            id: targetId,  // Use LocationSet ID
            name: route.name,
            travelMode: route.travelMode,
            isOptimized: false,  // Now a draft
            locationSetId: null,
            locations: locationSet.locations,
            segments: null,
            totalDistanceMeters: null,
            totalDurationSeconds: null,
            hotels: null
          };
        }
        // For unoptimized routes, just update locations
        if (route.id === targetId && !route.isOptimized) {
          return { ...route, locations: locationSet.locations };
        }
        return route;
      }));

      setNewLocationAddress('');
      setNewLocationLocality('');
      setNewLocationCountry('');
      setSearchHotels(false);
    } catch (err) {
      setError(err.message);
    } finally {
      setAddingLocation(false);
    }
  };

  // Обробник видалення локації з маршруту
  const handleDeleteLocation = async (routeId, locationSetId, locationId) => {
    setError('');
    const token = localStorage.getItem('token');

    // Use locationSetId if available (for optimized routes), otherwise use routeId (for unoptimized)
    const targetId = locationSetId || routeId;

    try {
      const response = await fetch(`http://localhost:8080/paths/${targetId}/locations/${locationId}`, {
        method: 'DELETE',
        headers: { 'Authorization': `Bearer ${token}` },
      });

      if (!response.ok) {
        const errorText = await response.text();
        throw new Error(errorText || 'Failed to delete location');
      }

      const locationSet = await response.json();

      // IMPORTANT: When deleting a location from an optimized route:
      // Backend deletes the optimized Path and returns the LocationSet
      // Frontend should replace the optimized route with a draft route
      setRoutes(prev => prev.map(route => {
        // If this was an optimized route (has locationSetId matching targetId)
        if (route.isOptimized && route.locationSetId === targetId) {
          // Replace with draft route (LocationSet)
          return {
            id: targetId,  // Use LocationSet ID
            name: route.name,
            travelMode: route.travelMode,
            isOptimized: false,  // Now a draft
            locationSetId: null,
            locations: locationSet.locations,
            segments: null,
            totalDistanceMeters: null,
            totalDurationSeconds: null,
            hotels: null
          };
        }
        // For unoptimized routes, just update locations
        if (route.id === targetId && !route.isOptimized) {
          return { ...route, locations: locationSet.locations };
        }
        return route;
      }));
    } catch (err) {
      setError(err.message);
    }
  };

  // Обробник видалення всього шляху/набору
  const handleDeletePath = async (routeId, isOptimized, locationSetId) => {
    if (!window.confirm('Are you sure you want to delete this route? This action cannot be undone.')) {
      return;
    }

    setError('');
    setDeletingPath(routeId);
    const token = localStorage.getItem('token');

    try {
      // For optimized paths, we need to delete both the Path and the LocationSet
      // For unoptimized paths, we just delete the LocationSet
      const idToDelete = isOptimized ? locationSetId : routeId;

      const response = await fetch(`http://localhost:8080/paths/${idToDelete}`, {
        method: 'DELETE',
        headers: { 'Authorization': `Bearer ${token}` },
      });

      if (!response.ok) {
        const errorText = await response.text();
        throw new Error(errorText || 'Failed to delete route');
      }

      // Remove the route from state
      setRoutes(prev => prev.filter(route => route.id !== routeId));

      // If this was the expanded route, collapse it
      if (expandedRoute === routeId) {
        setExpandedRoute(null);
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setDeletingPath(null);
    }
  };

  // Обробник оптимізації (делегує бекенду)
  const handleOptimize = async (routeId) => {
    setError('');
    setOptimizing(true);
    const token = localStorage.getItem('token');

    try {
      const response = await fetch(`http://localhost:8080/paths/${routeId}/optimize`, {
        method: 'POST',
        headers: { 'Authorization': `Bearer ${token}` },
      });

      if (!response.ok) {
        const errorText = await response.text();
        throw new Error(errorText || 'Failed to optimize route');
      }

      const optimizedRoute = await response.json();

      // Remove the unoptimized route (LocationSet) and add the optimized Path
      // The optimized route will have a different ID
      setRoutes(prev => [
        optimizedRoute,
        ...prev.filter(route => route.id !== routeId)
      ]);

      // Expand the newly optimized route
      setExpandedRoute(optimizedRoute.id);
    } catch (err) {
      setError(err.message);
    } finally {
      setOptimizing(false);
    }
  };

  // Логіка виходу з системи
  const handleLogout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    navigate('/login');
  };

  // Утиліти форматування для відображення
  const formatDuration = (seconds) => {
    const hours = Math.floor(seconds / 3600);
    const minutes = Math.floor((seconds % 3600) / 60);
    if (hours > 0) {
      return `${hours}h ${minutes}m`;
    }
    return `${minutes}m`;
  };

  const formatDistance = (meters) => {
    if (meters >= 1000) {
      return `${(meters / 1000).toFixed(2)} km`;
    }
    return `${meters} m`;
  };

  // Допоміжна функція для іконки режиму руху
  const getTravelModeIcon = (travelMode) => {
    switch(travelMode) {
      case 'WALKING':
        return '🚶';
      case 'DRIVING':
        return '🚗';
      case 'BICYCLING':
        return '🚴cd';
      default:
        return '🚶';
    }
  };

  // UI: заголовок, створення нового маршруту та список існуючих
  return (
    <div className="paths-page">
      <header className="paths-header">
        <h1>🗺️ Tourist Route Planner</h1>
        <div className="user-section">
          <span>👤 {username}</span>
          <button onClick={handleLogout} className="logout-btn">Logout</button>
        </div>
      </header>

      <div className="paths-content">
        {error && <div className="error-message">⚠️ {error}</div>}

        <section className="create-section">
          <h2>Create New Route</h2>
          <form onSubmit={handleCreateRoute} className="create-form">
            <input
              type="text"
              placeholder="Route name (e.g., 'Paris Tour')"
              value={newRouteName}
              onChange={(e) => setNewRouteName(e.target.value)}
              required
              disabled={creating}
            />
            <select
              value={newRouteTravelMode}
              onChange={(e) => setNewRouteTravelMode(e.target.value)}
              disabled={creating}
            >
              <option value="WALKING">🚶 Walking</option>
              <option value="DRIVING">🚗 Driving</option>
              <option value="BICYCLING">🚴 Bicycling</option>
            </select>
            <button type="submit" disabled={creating}>
              {creating ? 'Creating...' : '➕ Create'}
            </button>
          </form>
        </section>

        {loading && <div className="loading">Loading routes...</div>}

        {!loading && routes.length === 0 && (
          <div className="empty-state">
            <h3>No routes yet</h3>
            <p>Create your first route above!</p>
          </div>
        )}

        {!loading && routes.length > 0 && (
          <div className="routes-list">
            {routes.map((route) => {
              const isOptimized = route.isOptimized;
              const locations = route.locations || [];
              const isExpanded = expandedRoute === route.id;

              return (
                <div key={route.id} className={`route-card ${isOptimized ? 'optimized' : 'draft'}`}>
                  <div className="route-header">
                    <div className="route-header-content" onClick={() => setExpandedRoute(isExpanded ? null : route.id)}>
                      <h3>
                        {route.name}
                        <span className="badge">{isOptimized ? '✓ Optimized' : '📝 Draft'}</span>
                      </h3>
                      <span className="expand-icon">{isExpanded ? '▼' : '▶'}</span>
                    </div>
                    <button
                      className="btn-delete-path"
                      onClick={(e) => {
                        e.stopPropagation();
                        handleDeletePath(route.id, isOptimized, route.locationSetId);
                      }}
                      disabled={deletingPath === route.id}
                      title="Delete entire route"
                    >
                      {deletingPath === route.id ? '...' : '🗑️'}
                    </button>
                  </div>

                  {isExpanded && (
                    <div className="route-body">
                      {isOptimized ? (
                        <>
                          <div className="route-stats">
                            <span>{getTravelModeIcon(route.travelMode)} {route.travelMode}</span>
                            <span>📏 {formatDistance(route.totalDistanceMeters)}</span>
                            <span>⏱ {formatDuration(route.totalDurationSeconds)}</span>
                            <span>📍 {route.segments.length + 1} stops</span>
                          </div>

                          <div className="segments">
                            <h4>Optimized Route:</h4>
                            {route.segments.map((seg, i) => (
                              <div key={seg.id} className="segment">
                                <div className="segment-number">{i + 1}</div>
                                <div className="segment-details">
                                  <div className="location-info">
                                    <div className="location-name">{seg.startLocation.fullAddress}</div>
                                  </div>
                                  <div className="segment-arrow">
                                    →
                                    <div className="segment-info">
                                      {formatDistance(seg.distanceMeters)} • {formatDuration(seg.durationSeconds)}
                                    </div>
                                  </div>
                                  <div className="location-info">
                                    <div className="location-name">{seg.endLocation.fullAddress}</div>
                                  </div>
                                </div>
                              </div>
                            ))}
                          </div>

                          {route.hotels && route.hotels.length > 0 && (
                            <div className="hotels-section">
                              <h4>🏨 Hotels in Selected Cities:</h4>
                              {route.hotels.map((cityHotels, idx) => (
                                <div key={idx} className="city-hotels">
                                  <h5>{cityHotels.city}, {cityHotels.country}</h5>
                                  <div className="hotels-list">
                                    {cityHotels.hotels.map((hotel, hotelIdx) => (
                                      <div key={hotelIdx} className="hotel-card">
                                        <div className="hotel-name">{hotel.name}</div>
                                        <div className="hotel-info">
                                          <span>{hotel.city}</span>
                                          <a
                                            href={`https://www.google.com/search?q=${encodeURIComponent(hotel.name + ' ' + hotel.city)}`}
                                            target="_blank"
                                            rel="noopener noreferrer"
                                            className="hotel-link"
                                          >
                                            🔗 View Details
                                          </a>
                                        </div>
                                      </div>
                                    ))}
                                  </div>
                                </div>
                              ))}
                            </div>
                          )}

                           <div className="route-actions">
                            <div className="address-inputs">
                              <input
                                type="text"
                                placeholder="Street address (e.g. 'Zelena 8')"
                                value={newLocationAddress}
                                onChange={(e) => setNewLocationAddress(e.target.value)}
                                disabled={addingLocation}
                              />
                              <input
                                type="text"
                                placeholder="City (e.g., 'Lviv')"
                                value={newLocationLocality}
                                onChange={(e) => setNewLocationLocality(e.target.value)}
                                disabled={addingLocation}
                              />
                              <input
                                type="text"
                                placeholder="Country (e.g., 'UA' or 'Ukraine')"
                                value={newLocationCountry}
                                onChange={(e) => setNewLocationCountry(e.target.value)}
                                disabled={addingLocation}
                              />
                            </div>
                            <div className="checkbox-group">
                              <label>
                                <input
                                  type="checkbox"
                                  checked={searchHotels}
                                  onChange={(e) => setSearchHotels(e.target.checked)}
                                  disabled={addingLocation}
                                />
                                🏨 Search hotels in this city
                              </label>
                            </div>
                            <button
                              onClick={() => handleAddLocation(route.id, route.locationSetId)}
                              disabled={addingLocation || !newLocationAddress.trim() || !newLocationLocality.trim() || !newLocationCountry.trim()}
                            >
                              {addingLocation ? '...' : '➕ Add'}
                            </button>
                            <button
                              onClick={() => handleOptimize(route.locationSetId)}
                              disabled={optimizing}
                              className="btn-optimize"
                            >
                              {optimizing ? '🔄 Re-optimizing...' : '🔄 Re-optimize'}
                            </button>
                          </div>
                        </>
                      ) : (
                        <>
                          <div className="locations">
                            {locations.length === 0 ? (
                              <p className="hint">Add at least 2 locations to optimize the route</p>
                            ) : (
                              <>
                                <h4>Locations ({locations.length}):</h4>
                                {locations.map((loc, i) => (
                                  <div key={loc.id} className="location">
                                    <span className="location-number">{i + 1}</span>
                                    <span className="location-name">
                                      {loc.fullAddress}
                                      {loc.searchHotels && <span className="hotel-indicator" title="Hotels will be searched in this city">🏨</span>}
                                    </span>
                                    <button
                                      className="btn-delete"
                                      onClick={() => handleDeleteLocation(route.id, route.locationSetId, loc.id)}
                                      title="Remove location"
                                    >
                                      ❌
                                    </button>
                                  </div>
                                ))}
                              </>
                            )}
                          </div>

                           <div className="route-actions">
                            <div className="address-inputs">
                              <input
                                type="text"
                                placeholder="Street address (e.g. 'Zelena 8')"
                                value={newLocationAddress}
                                onChange={(e) => setNewLocationAddress(e.target.value)}
                                disabled={addingLocation}
                              />
                              <input
                                type="text"
                                placeholder="City (e.g., 'Lviv')"
                                value={newLocationLocality}
                                onChange={(e) => setNewLocationLocality(e.target.value)}
                                disabled={addingLocation}
                              />
                              <input
                                type="text"
                                placeholder="Country (e.g., 'UA' or 'Ukraine')"
                                value={newLocationCountry}
                                onChange={(e) => setNewLocationCountry(e.target.value)}
                                disabled={addingLocation}
                              />
                            </div>
                            <div className="checkbox-group">
                              <label>
                                <input
                                  type="checkbox"
                                  checked={searchHotels}
                                  onChange={(e) => setSearchHotels(e.target.checked)}
                                  disabled={addingLocation}
                                />
                                🏨 Search hotels in this city
                              </label>
                            </div>
                            <button
                              onClick={() => handleAddLocation(route.id, route.locationSetId)}
                              disabled={addingLocation || !newLocationAddress.trim() || !newLocationLocality.trim() || !newLocationCountry.trim()}
                            >
                              {addingLocation ? '...' : '➕ Add'}
                            </button>
                            {locations.length >= 2 && (
                              <button
                                onClick={() => handleOptimize(route.id)}
                                disabled={optimizing}
                                className="btn-optimize"
                              >
                                {optimizing ? '🔄 Optimizing...' : '🎯 Optimize'}
                              </button>
                            )}
                          </div>
                        </>
                      )}
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}

export default Paths;

