# CivisWork — Prevención Anti-Mobbing, PRL y OIT C190

Aplicación Android independiente (`com.aistudio.civiswork.nvpqlk`) lista para lanzamiento, centrada en la prevención del acoso laboral (NTP 854 INSST / ITSS 104-2021) y la violencia externa en mostradores de atención al público (Convenio 190 OIT).

## Módulos principales
1. **Escudo PRL**:
   - Selector de zonas de trabajo (Mostrador Atención Ciudadana, Sala de Reuniones, Oficina Abierta RRHH) con umbral dB ajustable.
   - **Mostrador SOS Silencioso (OIT C190)** con confirmación háptica discreta y guión disuasorio copiable.
   - **Escudo Verbal Efímero en RAM** (Opt-In con confirmación de Cartel Informativo PRL/RGPD): clasifica patrones de riesgo en RAM y purga el texto en `<50 ms`.
   - **Monitor Acústico de Sala** con indicador semicircular animado en tiempo real y **Pausa Reglamentaria de Desescalada 60s (NTP 854)**.
2. **Copiloto CNV**:
   - **Reescritor Asertivo CNV (NTP 854)** 100% on-device con métricas de sesión y exportación rápida (**Copiar / Compartir**).
   - **Equipos Saludables (Estándar ENWHP)** con reconocimientos positivos.
3. **ITSS & Nodos**:
   - Nodos Satélite PRL en centros de trabajo y filtros por canal (`SOS`, `Voz RAM`, `CNV`, `Acústico`).
   - Registro estadístico anónimo (0% texto literal o audio almacenado), sello criptográfico técnico `HMAC-SHA256`, exportación directa del **Acta Técnica PRL** y purga RGPD Art. 25.
