const jwt = require('jsonwebtoken');

function getJwtSecret() {
  return process.env.JWT_SECRET || 'sira_veterinario_jwt_secret_cambiar_en_produccion';
}

function requireAuth(req, res, next) {
  const authHeader = req.headers.authorization || '';
  if (!authHeader.startsWith('Bearer ')) {
    return res.status(401).json({ error: 'Token JWT requerido en header Authorization' });
  }

  const token = authHeader.slice(7).trim();
  if (!token) {
    return res.status(401).json({ error: 'Token JWT vacio' });
  }

  try {
    const payload = jwt.verify(token, getJwtSecret());
    req.user = {
      id: payload.id,
      nombre: payload.nombre,
      email: payload.email,
      rol: payload.rol
    };
    return next();
  } catch (err) {
    return res.status(401).json({ error: 'Token JWT invalido o expirado' });
  }
}

function requireRole(...rolesPermitidos) {
  return (req, res, next) => {
    if (!req.user) {
      return res.status(401).json({ error: 'Usuario no autenticado' });
    }
    if (!rolesPermitidos.includes(req.user.rol)) {
      return res.status(403).json({
        error: `Acceso denegado. Se requiere perfil: ${rolesPermitidos.join(' o ')}`
      });
    }
    return next();
  };
}

module.exports = { getJwtSecret, requireAuth, requireRole };
