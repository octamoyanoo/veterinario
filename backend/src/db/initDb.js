const fs = require('fs');
const path = require('path');
const mysql = require('mysql2/promise');
const bcrypt = require('bcryptjs');
require('dotenv').config();

async function initDatabase() {
  const host = process.env.DB_HOST || 'localhost';
  const port = Number(process.env.DB_PORT || 3306);
  const user = process.env.DB_USER || 'root';
  const password = process.env.DB_PASSWORD || '';
  const dbName = process.env.DB_NAME || 'sira_veterinario';

  const connection = await mysql.createConnection({
    host,
    port,
    user,
    password,
    multipleStatements: true
  });

  try {
    const schemaPath = path.join(__dirname, '..', '..', 'sql', 'schema.sql');
    const schemaSql = fs.readFileSync(schemaPath, 'utf8');
    await connection.query(schemaSql);
    await connection.query(`USE \`${dbName}\``);

    const [userRows] = await connection.query('SELECT COUNT(*) AS total FROM usuarios');
    if (userRows[0].total === 0) {
      const adminHash = await bcrypt.hash('admin123', 10);
      const userHash = await bcrypt.hash('user123', 10);

      await connection.query(
        'INSERT INTO usuarios (nombre, email, password_hash, rol) VALUES (?, ?, ?, ?), (?, ?, ?, ?)',
        [
          'Administrador SIRA', 'admin@sira.com', adminHash, 'admin',
          'Usuario Consulta', 'user@sira.com', userHash, 'user'
        ]
      );
      console.log('Usuarios iniciales creados (admin@sira.com / user@sira.com).');
    }

    const [pacRows] = await connection.query('SELECT COUNT(*) AS total FROM pacientes');
    if (pacRows[0].total === 0) {
      await connection.query(
        `INSERT INTO pacientes (codigo, nombre, dni, especie, sexo, obra_social, estado, fecha_alta) VALUES
         ('A-001', 'Luna', '38451200', 'Perro', 'hembra', 'OSDE Vet', 'EN_REFUGIO', '2026-08-12'),
         ('A-002', 'Mora', '40123987', 'Gato', 'hembra', 'Particular', 'EN_TRATAMIENTO', '2026-09-01'),
         ('A-003', 'Otto', '35908112', 'Perro', 'macho', 'VetCare', 'RESERVADO', '2026-07-15'),
         ('A-004', 'Pipa', '42776543', 'Gato', 'hembra', 'Particular', 'ADOPTADO', '2026-06-10'),
         ('A-005', 'Roco', '39661234', 'Perro', 'macho', 'Swiss Vet', 'EN_REFUGIO', '2026-08-20')`
      );
      console.log('Pacientes iniciales creados.');
    }

    const [turnosRows] = await connection.query('SELECT COUNT(*) AS total FROM turnos');
    if (turnosRows[0].total === 0) {
      const [pacientes] = await connection.query('SELECT id, nombre FROM pacientes ORDER BY id ASC LIMIT 3');
      if (pacientes.length >= 2) {
        await connection.query(
          `INSERT INTO turnos (paciente_id, usuario_id, fecha, motivo, estado) VALUES
           (?, 1, '2026-12-10 09:30', 'Vacunacion antirrabica anual', 'CONFIRMADO'),
           (?, 1, '2026-12-12 11:00', 'Control general y desparasitacion', 'PENDIENTE'),
           (?, 2, '2026-12-15 16:00', 'Revision clinica post-tratamiento', 'PENDIENTE')`,
          [pacientes[0].id, pacientes[0].id, pacientes[1].id]
        );
        console.log('Turnos iniciales creados.');
      }
    }

    console.log('Base de datos SIRA inicializada correctamente.');
  } finally {
    await connection.end();
  }
}

if (require.main === module) {
  initDatabase()
    .then(() => process.exit(0))
    .catch((err) => {
      console.error('Error inicializando base de datos:', err.message);
      process.exit(1);
    });
}

module.exports = { initDatabase };
