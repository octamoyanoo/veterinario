const mysql = require('mysql2/promise');
require('dotenv').config();

function createPool(overrides = {}) {
  return mysql.createPool({
    host: overrides.host || process.env.DB_HOST || 'localhost',
    port: Number(overrides.port || process.env.DB_PORT || 3306),
    user: overrides.user || process.env.DB_USER || 'root',
    password: overrides.password !== undefined ? overrides.password : (process.env.DB_PASSWORD || ''),
    database: overrides.database || process.env.DB_NAME || 'sira_veterinario',
    waitForConnections: true,
    connectionLimit: 10,
    queueLimit: 0
  });
}

module.exports = { createPool };
