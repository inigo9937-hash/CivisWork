# CivisWork — Prevención Anti-Mobbing, PRL y OIT C190

Aplicación Android independiente (`com.aistudio.civiswork.nvpqlk`) centrada en la prevención del acoso laboral (NTP 854 INSST / ITSS 104-2021) y la violencia externa en mostradores de atención al público (Convenio 190 OIT).

## Módulos principales
1. **Escudo PRL**:
   - Selector de zonas de trabajo (Mostrador Atención Ciudadana, Sala de Reuniones, Oficina Abierta RRHH).
   - **Mostrador SOS Silencioso (OIT C190)** para solicitar apoyo discreto ante agresiones verbales externas.
   - **Escudo Verbal Efímero en RAM** (Opt-In con confirmación de Cartel Informativo PRL/RGPD): clasifica patrones de riesgo en RAM y purga el texto en `<50 ms`.
   - **Monitor Acústico de Sala** (Simulador / Micrófono local en RAM sin grabación).
2. **Copiloto CNV**:
   - **Reescritor Asertivo CNV (NTP 854)** 100% on-device para neutralizar coacción, humillación o aislamiento antes de enviar mensajes internos.
   - **Equipos Saludables (Estándar ENWHP)** con reconocimientos positivos.
3. **ITSS & Nodos**:
   - Nodos Satélite PRL en centros de trabajo, registro estadístico anónimo (0% texto literal o audio almacenado), sello criptográfico técnico `HMAC-SHA256` y purga RGPD Art. 25.
