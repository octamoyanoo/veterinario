const test = require('node:test');
const assert = require('node:assert/strict');
const bcrypt = require('bcryptjs');
const { createApp } = require('../src/app');

function createInMemoryStore() {
  const adminHash = bcrypt.hashSync('admin123', 4);
  const userHash = bcrypt.hashSync('user123', 4);

  const users = [
    { id: 1, nombre: 'Admin SIRA', email: 'admin@sira.com', password_hash: adminHash, rol: 'admin' },
    { id: 2, nombre: 'User SIRA', email: 'user@sira.com', password_hash: userHash, rol: 'user' }
  ];

  let nextPacienteId = 3;
  const pacientes = [
    {
      id: 1,
      codigo: 'A-001',
      nombre: 'Luna',
      dni: '38451200',
      especie: 'Perro',
      sexo: 'hembra',
      obra_social: 'OSDE Vet',
      estado: 'EN_REFUGIO',
      fecha_alta: '2026-08-12'
    },
    {
      id: 2,
      codigo: 'A-002',
      nombre: 'Mora',
      dni: '40123987',
      especie: 'Gato',
      sexo: 'hembra',
      obra_social: 'Particular',
      estado: 'EN_TRATAMIENTO',
      fecha_alta: '2026-09-01'
    }
  ];

  let nextTurnoId = 2;
  const turnos = [
    {
      id: 1,
      paciente_id: 1,
      usuario_id: 1,
      fecha: '2026-12-10 09:30',
      motivo: 'Vacuna anual',
      estado: 'CONFIRMADO'
    }
  ];

  return {
    async findUserByEmail(email) {
      return users.find((u) => u.email === email) || null;
    },
    async createUser({ nombre, email, passwordHash, rol }) {
      const u = { id: users.length + 1, nombre, email, password_hash: passwordHash, rol };
      users.push(u);
      return { id: u.id, nombre, email, rol };
    },
    async listPacientes(q = '') {
      const f = q.trim().toLowerCase();
      if (!f) return [...pacientes];
      return pacientes.filter((p) =>
        [p.nombre, p.dni, p.codigo, p.especie, p.estado, p.obra_social]
          .some((v) => v && v.toLowerCase().includes(f))
      );
    },
    async getPacienteById(id) {
      return pacientes.find((p) => p.id === id) || null;
    },
    async createPaciente(data) {
      if (pacientes.some((p) => p.dni === data.dni)) {
        const err = new Error('Duplicate DNI');
        err.code = 'ER_DUP_ENTRY';
        throw err;
      }
      const created = { id: nextPacienteId++, ...data };
      pacientes.push(created);
      return created;
    },
    async updatePaciente(id, data) {
      const idx = pacientes.findIndex((p) => p.id === id);
      if (idx === -1) return null;
      pacientes[idx] = { ...pacientes[idx], ...data };
      return pacientes[idx];
    },
    async deletePaciente(id) {
      const idx = pacientes.findIndex((p) => p.id === id);
      if (idx === -1) return false;
      pacientes.splice(idx, 1);
      return true;
    },
    async listTurnos({ pacienteId, estado, q } = {}) {
      return turnos
        .filter((t) => !pacienteId || t.paciente_id === Number(pacienteId))
        .filter((t) => !estado || t.estado === estado)
        .map((t) => {
          const p = pacientes.find((x) => x.id === t.paciente_id) || {};
          return {
            ...t,
            paciente_nombre: p.nombre || '',
            paciente_dni: p.dni || '',
            paciente_especie: p.especie || ''
          };
        })
        .filter((t) => {
          if (!q || !q.trim()) return true;
          const f = q.trim().toLowerCase();
          return [t.paciente_nombre, t.paciente_dni, t.motivo, t.estado]
            .some((v) => v && v.toLowerCase().includes(f));
        });
    },
    async getTurnoById(id) {
      const t = turnos.find((x) => x.id === id);
      if (!t) return null;
      const p = pacientes.find((x) => x.id === t.paciente_id) || {};
      return { ...t, paciente_nombre: p.nombre || '', paciente_dni: p.dni || '', paciente_especie: p.especie || '' };
    },
    async createTurno(data) {
      const created = { id: nextTurnoId++, ...data };
      turnos.push(created);
      return this.getTurnoById(created.id);
    },
    async updateTurno(id, data) {
      const idx = turnos.findIndex((t) => t.id === id);
      if (idx === -1) return null;
      turnos[idx] = { ...turnos[idx], ...data };
      return this.getTurnoById(id);
    },
    async deleteTurno(id) {
      const idx = turnos.findIndex((t) => t.id === id);
      if (idx === -1) return false;
      turnos.splice(idx, 1);
      return true;
    }
  };
}

async function startTestServer() {
  const app = createApp(createInMemoryStore());
  const server = await new Promise((resolve) => {
    const s = app.listen(0, () => resolve(s));
  });
  const port = server.address().port;
  return {
    baseUrl: `http://127.0.0.1:${port}`,
    close: () => new Promise((resolve) => server.close(resolve))
  };
}

test('Auth JWT, roles admin/user, y CRUD completo de pacientes y turnos', async () => {
  const { baseUrl, close } = await startTestServer();
  try {
    // 1. Acceso sin token debe devolver 401
    const unauth = await fetch(`${baseUrl}/api/pacientes`);
    assert.equal(unauth.status, 401);

    // 2. Login invalido devuelve 401
    const badLogin = await fetch(`${baseUrl}/api/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: 'admin@sira.com', password: 'wrong' })
    });
    assert.equal(badLogin.status, 401);

    // 3. Login valido como user
    const userLogin = await fetch(`${baseUrl}/api/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: 'user@sira.com', password: 'user123' })
    });
    assert.equal(userLogin.status, 200);
    const userSession = await userLogin.json();
    assert.ok(userSession.token);
    assert.equal(userSession.user.rol, 'user');

    // 4. User puede consultar pacientes y buscar por DNI
    const searchRes = await fetch(`${baseUrl}/api/pacientes?q=38451200`, {
      headers: { Authorization: `Bearer ${userSession.token}` }
    });
    assert.equal(searchRes.status, 200);
    const found = await searchRes.json();
    assert.equal(found.length, 1);
    assert.equal(found[0].nombre, 'Luna');

    // 5. User NO puede crear, modificar ni eliminar pacientes (403)
    const userCreatePac = await fetch(`${baseUrl}/api/pacientes`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${userSession.token}`
      },
      body: JSON.stringify({ nombre: 'Thor', dni: '99888777', especie: 'Perro' })
    });
    assert.equal(userCreatePac.status, 403);

    // 6. User SI puede solicitar un turno (queda PENDIENTE aunque intente mandar CONFIRMADO)
    const userReqTurno = await fetch(`${baseUrl}/api/turnos`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${userSession.token}`
      },
      body: JSON.stringify({
        paciente_id: 2,
        fecha: '2026-12-20 15:00',
        motivo: 'Control de rutina',
        estado: 'CONFIRMADO'
      })
    });
    assert.equal(userReqTurno.status, 201);
    const createdUserTurno = await userReqTurno.json();
    assert.equal(createdUserTurno.estado, 'PENDIENTE');

    // 7. User NO puede editar ni borrar turnos (403)
    const userEditTurno = await fetch(`${baseUrl}/api/turnos/${createdUserTurno.id}`, {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${userSession.token}`
      },
      body: JSON.stringify({ estado: 'CONFIRMADO' })
    });
    assert.equal(userEditTurno.status, 403);

    // 8. Login como admin
    const adminLogin = await fetch(`${baseUrl}/api/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: 'admin@sira.com', password: 'admin123' })
    });
    assert.equal(adminLogin.status, 200);
    const adminSession = await adminLogin.json();
    assert.equal(adminSession.user.rol, 'admin');

    // 9. Admin crea paciente nuevo
    const adminCreatePac = await fetch(`${baseUrl}/api/pacientes`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${adminSession.token}`
      },
      body: JSON.stringify({
        codigo: 'A-003',
        nombre: 'Thor',
        dni: '99888777',
        especie: 'Perro',
        obra_social: 'OSDE Vet',
        estado: 'ACTIVO'
      })
    });
    assert.equal(adminCreatePac.status, 201);
    const thor = await adminCreatePac.json();
    assert.equal(thor.nombre, 'Thor');

    // 10. Admin actualiza turno y lo confirma
    const adminUpdateTurno = await fetch(`${baseUrl}/api/turnos/${createdUserTurno.id}`, {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${adminSession.token}`
      },
      body: JSON.stringify({ estado: 'CONFIRMADO' })
    });
    assert.equal(adminUpdateTurno.status, 200);
    const updatedTurno = await adminUpdateTurno.json();
    assert.equal(updatedTurno.estado, 'CONFIRMADO');

    // 11. Admin elimina turno y paciente
    const delTurno = await fetch(`${baseUrl}/api/turnos/${createdUserTurno.id}`, {
      method: 'DELETE',
      headers: { Authorization: `Bearer ${adminSession.token}` }
    });
    assert.equal(delTurno.status, 200);

    const delPac = await fetch(`${baseUrl}/api/pacientes/${thor.id}`, {
      method: 'DELETE',
      headers: { Authorization: `Bearer ${adminSession.token}` }
    });
    assert.equal(delPac.status, 200);
  } finally {
    await close();
  }
});
