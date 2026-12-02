const express = require('express');
const { requireAuth, requireRole } = require('../middleware/auth');

function normalizeDate(input) {
  if (!input || !String(input).trim()) {
    return new Date().toISOString().slice(0, 10);
  }
  const str = String(input).trim();
  const ddmmyyyy = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(str);
  if (ddmmyyyy) {
    return `${ddmmyyyy[3]}-${ddmmyyyy[2]}-${ddmmyyyy[1]}`;
  }
  return str.slice(0, 10);
}

function createPacientesRouter(store) {
  const router = express.Router();

  router.use(requireAuth);

  // GET /api/pacientes?q=...
  router.get('/', async (req, res, next) => {
    try {
      const q = req.query.q || '';
      const pacientes = await store.listPacientes(q);
      return res.json(pacientes);
    } catch (err) {
      return next(err);
    }
  });

  // GET /api/pacientes/:id (incluye datos del paciente y sus turnos asociados)
  router.get('/:id', async (req, res, next) => {
    try {
      const id = Number(req.params.id);
      if (!Number.isInteger(id) || id <= 0) {
        return res.status(400).json({ error: 'ID de paciente invalido' });
      }
      const paciente = await store.getPacienteById(id);
      if (!paciente) {
        return res.status(404).json({ error: 'Paciente no encontrado' });
      }
      const turnos = await store.listTurnos({ pacienteId: id });
      return res.json({ ...paciente, turnos });
    } catch (err) {
      return next(err);
    }
  });

  // POST /api/pacientes (solo admin)
  router.post('/', requireRole('admin'), async (req, res, next) => {
    try {
      const nombre = (req.body.nombre || '').trim();
      const dni = (req.body.dni || '').trim();
      const especie = (req.body.especie || '').trim();
      const codigo = req.body.codigo !== undefined ? String(req.body.codigo).trim() : null;
      const sexo = (req.body.sexo || 'hembra').trim();
      const obra_social = (req.body.obra_social || 'Particular').trim();
      const estado = (req.body.estado || 'EN_TRATAMIENTO').trim();
      const fecha_alta = normalizeDate(req.body.fecha_alta);

      if (!nombre || !dni || !especie) {
        return res.status(400).json({
          error: 'Nombre, DNI y Especie son datos obligatorios para registrar un paciente'
        });
      }

      const created = await store.createPaciente({
        codigo,
        nombre,
        dni,
        especie,
        sexo,
        obra_social,
        estado,
        fecha_alta
      });
      return res.status(201).json(created);
    } catch (err) {
      if (err.code === 'ER_DUP_ENTRY' || err.statusCode === 409) {
        return res.status(409).json({ error: 'Ya existe un paciente registrado con ese DNI' });
      }
      return next(err);
    }
  });

  // PUT /api/pacientes/:id (solo admin)
  router.put('/:id', requireRole('admin'), async (req, res, next) => {
    try {
      const id = Number(req.params.id);
      if (!Number.isInteger(id) || id <= 0) {
        return res.status(400).json({ error: 'ID de paciente invalido' });
      }

      const payload = {};
      if (req.body.codigo !== undefined) payload.codigo = String(req.body.codigo).trim();
      if (req.body.nombre !== undefined) payload.nombre = String(req.body.nombre).trim();
      if (req.body.dni !== undefined) payload.dni = String(req.body.dni).trim();
      if (req.body.especie !== undefined) payload.especie = String(req.body.especie).trim();
      if (req.body.sexo !== undefined) payload.sexo = String(req.body.sexo).trim();
      if (req.body.obra_social !== undefined) payload.obra_social = String(req.body.obra_social).trim();
      if (req.body.estado !== undefined) payload.estado = String(req.body.estado).trim();
      if (req.body.fecha_alta !== undefined) payload.fecha_alta = normalizeDate(req.body.fecha_alta);

      if (payload.nombre === '' || payload.dni === '' || payload.especie === '') {
        return res.status(400).json({ error: 'Nombre, DNI y Especie no pueden quedar vacios' });
      }

      const updated = await store.updatePaciente(id, payload);
      if (!updated) {
        return res.status(404).json({ error: 'Paciente no encontrado' });
      }
      return res.json(updated);
    } catch (err) {
      if (err.code === 'ER_DUP_ENTRY' || err.statusCode === 409) {
        return res.status(409).json({ error: 'Ya existe un paciente registrado con ese DNI' });
      }
      return next(err);
    }
  });

  // DELETE /api/pacientes/:id (solo admin)
  router.delete('/:id', requireRole('admin'), async (req, res, next) => {
    try {
      const id = Number(req.params.id);
      if (!Number.isInteger(id) || id <= 0) {
        return res.status(400).json({ error: 'ID de paciente invalido' });
      }
      const deleted = await store.deletePaciente(id);
      if (!deleted) {
        return res.status(404).json({ error: 'Paciente no encontrado' });
      }
      return res.json({ message: 'Paciente eliminado correctamente', id });
    } catch (err) {
      return next(err);
    }
  });

  return router;
}

module.exports = { createPacientesRouter };
