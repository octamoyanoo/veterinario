const express = require('express');
const cors = require('cors');
const { MySqlStore } = require('./db/mysqlStore');
const { createAuthRouter } = require('./routes/authRoutes');
const { createPacientesRouter } = require('./routes/pacientesRoutes');
const { createTurnosRouter } = require('./routes/turnosRoutes');

function createApp(store = new MySqlStore()) {
  const app = express();

  app.use(cors());
  app.use(express.json());

  app.get('/api/health', (req, res) => {
    res.json({ ok: true, service: 'SIRA API' });
  });

  app.use('/api/auth', createAuthRouter(store));
  app.use('/api/pacientes', createPacientesRouter(store));
  app.use('/api/turnos', createTurnosRouter(store));

  app.use((req, res) => {
    res.status(404).json({ error: 'Ruta no encontrada' });
  });

  app.use((err, req, res, _next) => {
    console.error('[API Error]', err);
    res.status(err.statusCode || 500).json({
      error: err.message || 'Error interno del servidor'
    });
  });

  return app;
}

module.exports = { createApp };
