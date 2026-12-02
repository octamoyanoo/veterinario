const express = require('express');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const { getJwtSecret, requireAuth, requireRole } = require('../middleware/auth');

function createAuthRouter(store) {
  const router = express.Router();

  router.post('/login', async (req, res, next) => {
    try {
      const email = (req.body.email || '').trim().toLowerCase();
      const password = req.body.password !== undefined ? req.body.password : req.body.clave;

      if (!email || !password) {
        return res.status(400).json({ error: 'Debe ingresar email y clave' });
      }

      const user = await store.findUserByEmail(email);
      if (!user) {
        return res.status(401).json({ error: 'Credenciales invalidas' });
      }

      const validPassword = await bcrypt.compare(String(password), user.password_hash);
      if (!validPassword) {
        return res.status(401).json({ error: 'Credenciales invalidas' });
      }

      const userPayload = {
        id: user.id,
        nombre: user.nombre,
        email: user.email,
        rol: user.rol
      };

      const token = jwt.sign(userPayload, getJwtSecret(), {
        expiresIn: process.env.JWT_EXPIRES_IN || '8h'
      });

      return res.json({ token, user: userPayload });
    } catch (err) {
      return next(err);
    }
  });

  router.get('/me', requireAuth, (req, res) => {
    res.json({ user: req.user });
  });

  router.post('/register', requireAuth, requireRole('admin'), async (req, res, next) => {
    try {
      const nombre = (req.body.nombre || '').trim();
      const email = (req.body.email || '').trim().toLowerCase();
      const password = req.body.password !== undefined ? req.body.password : req.body.clave;
      const rol = req.body.rol === 'admin' ? 'admin' : 'user';

      if (!nombre || !email || !password) {
        return res.status(400).json({ error: 'Nombre, email y clave son obligatorios' });
      }

      const existing = await store.findUserByEmail(email);
      if (existing) {
        return res.status(409).json({ error: 'Ya existe un usuario con ese email' });
      }

      const passwordHash = await bcrypt.hash(String(password), 10);
      const created = await store.createUser({ nombre, email, passwordHash, rol });
      return res.status(201).json({ user: created });
    } catch (err) {
      return next(err);
    }
  });

  return router;
}

module.exports = { createAuthRouter };
