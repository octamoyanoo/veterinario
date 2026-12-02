const express = require('express');
const { requireAuth, requireRole } = require('../middleware/auth');

const ESTADOS_VALIDOS = new Set(['PENDIENTE', 'CONFIRMADO', 'ATENDIDO', 'CANCELADO']);

function createTurnosRouter(store) {
  const router = express.Router();

  router.use(requireAuth);

  // GET /api/turnos?pacienteId=&estado=&q=
  router.get('/', async (req, res, next) => {
    try {
      const { pacienteId, estado, q } = req.query;
      const turnos = await store.listTurnos({ pacienteId, estado, q });
      return res.json(turnos);
    } catch (err) {
      return next(err);
    }
  });

  // GET /api/turnos/:id
  router.get('/:id', async (req, res, next) => {
    try {
      const id = Number(req.params.id);
      if (!Number.isInteger(id) || id <= 0) {
        return res.status(400).json({ error: 'ID de turno invalido' });
      }
      const turno = await store.getTurnoById(id);
      if (!turno) {
        return res.status(404).json({ error: 'Turno no encontrado' });
      }
      return res.json(turno);
    } catch (err) {
      return next(err);
    }
  });

  // POST /api/turnos (admin crea/asigna turno; user solicita turno -> estado PENDIENTE)
  router.post('/', async (req, res, next) => {
    try {
      const pacienteId = Number(req.body.paciente_id);
      const fecha = (req.body.fecha || '').trim();
      const motivo = (req.body.motivo || '').trim();

      if (!Number.isInteger(pacienteId) || pacienteId <= 0 || !fecha || !motivo) {
        return res.status(400).json({
          error: 'Paciente, fecha y motivo son obligatorios para registrar un turno'
        });
      }

      const paciente = await store.getPacienteById(pacienteId);
      if (!paciente) {
        return res.status(404).json({ error: 'El paciente especificado no existe' });
      }

      let estado = 'PENDIENTE';
      if (req.user.rol === 'admin' && req.body.estado) {
        const requested = String(req.body.estado).trim().toUpperCase();
        if (!ESTADOS_VALIDOS.has(requested)) {
          return res.status(400).json({ error: 'Estado de turno invalido' });
        }
        estado = requested;
      }

      const created = await store.createTurno({
        paciente_id: pacienteId,
        usuario_id: req.user.id,
        fecha,
        motivo,
        estado
      });
      return res.status(201).json(created);
    } catch (err) {
      return next(err);
    }
  });

  // PUT /api/turnos/:id (solo admin)
  router.put('/:id', requireRole('admin'), async (req, res, next) => {
    try {
      const id = Number(req.params.id);
      if (!Number.isInteger(id) || id <= 0) {
        return res.status(400).json({ error: 'ID de turno invalido' });
      }

      const payload = {};
      if (req.body.paciente_id !== undefined) {
        const pid = Number(req.body.paciente_id);
        const pac = await store.getPacienteById(pid);
        if (!pac) {
          return res.status(404).json({ error: 'El paciente especificado no existe' });
        }
        payload.paciente_id = pid;
      }
      if (req.body.fecha !== undefined) payload.fecha = String(req.body.fecha).trim();
      if (req.body.motivo !== undefined) payload.motivo = String(req.body.motivo).trim();
      if (req.body.estado !== undefined) {
        const estado = String(req.body.estado).trim().toUpperCase();
        if (!ESTADOS_VALIDOS.has(estado)) {
          return res.status(400).json({ error: 'Estado de turno invalido' });
        }
        payload.estado = estado;
      }

      if (payload.fecha === '' || payload.motivo === '') {
        return res.status(400).json({ error: 'Fecha y motivo no pueden quedar vacios' });
      }

      const updated = await store.updateTurno(id, payload);
      if (!updated) {
        return res.status(404).json({ error: 'Turno no encontrado' });
      }
      return res.json(updated);
    } catch (err) {
      return next(err);
    }
  });

  // DELETE /api/turnos/:id (solo admin)
  router.delete('/:id', requireRole('admin'), async (req, res, next) => {
    try {
      const id = Number(req.params.id);
      if (!Number.isInteger(id) || id <= 0) {
        return res.status(400).json({ error: 'ID de turno invalido' });
      }
      const deleted = await store.deleteTurno(id);
      if (!deleted) {
        return res.status(404).json({ error: 'Turno no encontrado' });
      }
      return res.json({ message: 'Turno eliminado correctamente', id });
    } catch (err) {
      return next(err);
    }
  });

  return router;
}

module.exports = { createTurnosRouter };
