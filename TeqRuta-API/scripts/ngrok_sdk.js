#!/usr/bin/env node
/*
 * Puente opcional con el SDK oficial de Ngrok (@ngrok/ngrok).
 *
 * Sirve como alternativa cuando el agente Ngrok de linea de comandos no se
 * puede ejecutar en el equipo (por ejemplo, por una politica corporativa).
 * El SDK no requiere el binario `ngrok`: se conecta directamente usando
 * NGROK_AUTHTOKEN y, si se indica, NGROK_DOMAIN / --domain.
 *
 * Uso:
 *   node scripts/ngrok_sdk.js --port 5000 [--domain mi-dominio.ngrok-free.dev]
 *
 * Salida:
 *   NGROK_URL=https://mi-dominio.ngrok-free.dev
 */

"use strict";

const ngrok = require("@ngrok/ngrok");

function leerArgumento(nombre, defecto = "") {
  const pos = process.argv.indexOf(nombre);
  if (pos !== -1 && pos + 1 < process.argv.length) {
    return process.argv[pos + 1];
  }
  return defecto;
}

async function main() {
  const puerto = Number.parseInt(
    leerArgumento("--port", process.env.PORT || "5000"),
    10
  );
  if (!Number.isFinite(puerto) || puerto <= 0) {
    console.error("NGROK_ERROR=Puerto local invalido");
    process.exit(1);
  }

  const dominio = leerArgumento(
    "--domain",
    process.env.NGROK_DOMAIN || ""
  )
    .trim()
    .replace(/^https?:\/\//, "")
    .replace(/\/+$/, "");

  const opciones = {
    addr: puerto,
    authtoken_from_env: true,
  };
  if (dominio) {
    opciones.domain = dominio;
  }

  try {
    const listener = await ngrok.forward(opciones);
    console.log(`NGROK_URL=${String(listener.url()).replace(/\/+$/, "")}`);

    // Mantener vivo el proceso y el tunel hasta que lo terminen.
    const latido = setInterval(() => {}, 60_000);
    const cerrar = async () => {
      clearInterval(latido);
      try {
        if (typeof listener.close === "function") {
          await listener.close();
        }
      } catch (_) {
        // El proceso esta por terminar; se ignora cualquier error al cerrar.
      }
      process.exit(0);
    };
    process.on("SIGTERM", cerrar);
    process.on("SIGINT", cerrar);
  } catch (err) {
    const detalle = err && err.message ? err.message : String(err);
    console.error(`NGROK_ERROR=${detalle}`);
    process.exit(1);
  }
}

main();
