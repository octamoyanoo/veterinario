const { createPool } = require('../config/db');

class MySqlStore {
  constructor(pool = createPool()) {
    this.pool = pool;
  }

  async findUserByEmail(email) {
    const [rows] = await this.pool.query(
      'SELECT id, nombre, email, password_hash, rol FROM usuarios WHERE email = ? LIMIT 1',
      [email]
    );
    return rows[0] || null;
  }

  async createUser({ nombre, email, passwordHash, rol = 'user' }) {
    const [result] = await this.pool.query(
      'INSERT INTO usuarios (nombre, email, password_hash, rol) VALUES (?, ?, ?, ?)',
      [nombre, email, passwordHash, rol]
    );
    return { id: result.insertId, nombre, email, rol };
  }

  async listPacientes(q = '') {
    const filtro = (q || '').trim();
    if (!filtro) {
      const [rows] = await this.pool.query(
        `SELECT id, codigo, nombre, dni, especie, sexo, obra_social, estado,
                DATE_FORMAT(fecha_alta, '%Y-%m-%d') AS fecha_alta
         FROM pacientes
         ORDER BY id ASC`
      );
      return rows;
    }

    const like = `%${filtro}%`;
    const [rows] = await this.pool.query(
      `SELECT id, codigo, nombre, dni, especie, sexo, obra_social, estado,
              DATE_FORMAT(fecha_alta, '%Y-%m-%d') AS fecha_alta
       FROM pacientes
       WHERE nombre LIKE ? OR dni LIKE ? OR codigo LIKE ? OR especie LIKE ? OR estado LIKE ? OR obra_social LIKE ?
       ORDER BY id ASC`,
      [like, like, like, like, like, like]
    );
    return rows;
  }

  async getPacienteById(id) {
    const [rows] = await this.pool.query(
      `SELECT id, codigo, nombre, dni, especie, sexo, obra_social, estado,
              DATE_FORMAT(fecha_alta, '%Y-%m-%d') AS fecha_alta
       FROM pacientes WHERE id = ? LIMIT 1`,
      [id]
    );
    return rows[0] || null;
  }

  async createPaciente({ codigo, nombre, dni, especie, sexo, obra_social, estado, fecha_alta }) {
    const [result] = await this.pool.query(
      `INSERT INTO pacientes (codigo, nombre, dni, especie, sexo, obra_social, estado, fecha_alta)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
      [
        codigo || null,
        nombre,
        dni,
        especie,
        sexo || 'hembra',
        obra_social || 'Particular',
        estado || 'EN_TRATAMIENTO',
        fecha_alta
      ]
    );
    return this.getPacienteById(result.insertId);
  }

  async updatePaciente(id, { codigo, nombre, dni, especie, sexo, obra_social, estado, fecha_alta }) {
    const existing = await this.getPacienteById(id);
    if (!existing) return null;

    await this.pool.query(
      `UPDATE pacientes
       SET codigo = ?, nombre = ?, dni = ?, especie = ?, sexo = ?, obra_social = ?, estado = ?, fecha_alta = ?
       WHERE id = ?`,
      [
        codigo !== undefined ? codigo : existing.codigo,
        nombre !== undefined ? nombre : existing.nombre,
        dni !== undefined ? dni : existing.dni,
        especie !== undefined ? especie : existing.especie,
        sexo !== undefined ? sexo : existing.sexo,
        obra_social !== undefined ? obra_social : existing.obra_social,
        estado !== undefined ? estado : existing.estado,
        fecha_alta !== undefined ? fecha_alta : existing.fecha_alta,
        id
      ]
    );
    return this.getPacienteById(id);
  }

  async deletePaciente(id) {
    const [result] = await this.pool.query('DELETE FROM pacientes WHERE id = ?', [id]);
    return result.affectedRows > 0;
  }

  async listTurnos({ pacienteId, estado, q } = {}) {
    const conditions = [];
    const params = [];

    if (pacienteId) {
      conditions.push('t.paciente_id = ?');
      params.push(Number(pacienteId));
    }
    if (estado) {
      conditions.push('t.estado = ?');
      params.push(estado);
    }
    if (q && q.trim()) {
      const like = `%${q.trim()}%`;
      conditions.push('(p.nombre LIKE ? OR p.dni LIKE ? OR t.motivo LIKE ? OR t.estado LIKE ?)');
      params.push(like, like, like, like);
    }

    const whereClause = conditions.length > 0 ? `WHERE ${conditions.join(' AND ')}` : '';
    const [rows] = await this.pool.query(
      `SELECT t.id, t.paciente_id, t.usuario_id, t.fecha, t.motivo, t.estado,
              p.nombre AS paciente_nombre, p.dni AS paciente_dni, p.especie AS paciente_especie
       FROM turnos t
       INNER JOIN pacientes p ON p.id = t.paciente_id
       ${whereClause}
       ORDER BY t.fecha ASC, t.id ASC`,
      params
    );
    return rows;
  }

  async getTurnoById(id) {
    const [rows] = await this.pool.query(
      `SELECT t.id, t.paciente_id, t.usuario_id, t.fecha, t.motivo, t.estado,
              p.nombre AS paciente_nombre, p.dni AS paciente_dni, p.especie AS paciente_especie
       FROM turnos t
       INNER JOIN pacientes p ON p.id = t.paciente_id
       WHERE t.id = ? LIMIT 1`,
      [id]
    );
    return rows[0] || null;
  }

  async createTurno({ paciente_id, usuario_id, fecha, motivo, estado }) {
    const [result] = await this.pool.query(
      `INSERT INTO turnos (paciente_id, usuario_id, fecha, motivo, estado)
       VALUES (?, ?, ?, ?, ?)`,
      [Number(paciente_id), usuario_id || null, fecha, motivo, estado || 'PENDIENTE']
    );
    return this.getTurnoById(result.insertId);
  }

  async updateTurno(id, { paciente_id, fecha, motivo, estado }) {
    const existing = await this.getTurnoById(id);
    if (!existing) return null;

    await this.pool.query(
      `UPDATE turnos
       SET paciente_id = ?, fecha = ?, motivo = ?, estado = ?
       WHERE id = ?`,
      [
        paciente_id !== undefined ? Number(paciente_id) : existing.paciente_id,
        fecha !== undefined ? fecha : existing.fecha,
        motivo !== undefined ? motivo : existing.motivo,
        estado !== undefined ? estado : existing.estado,
        id
      ]
    );
    return this.getTurnoById(id);
  }

  async deleteTurno(id) {
    const [result] = await this.pool.query('DELETE FROM turnos WHERE id = ?', [id]);
    return result.affectedRows > 0;
  }
}

module.exports = { MySqlStore };
