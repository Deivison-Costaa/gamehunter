# 0001 — Alertas de preço por AlarmManager + WorkManager, sem FCM

**Contexto.** O app não tem servidor próprio e a verificação precisa rodar em horário que o usuário escolhe, mesmo com o app fechado.

**Decisão.** `AlarmManager.setExactAndAllowWhileIdle` dispara no horário; o receiver enfileira um `PriceAlertWorker` (expedited) e reagenda o próximo alarme. Sem FCM e sem serviço foreground próprio (o worker tenta `setForeground` e segue sem ele se o sistema recusar). A lógica fica em `PriceAlertRunner`, sem dependência de Android (testável na JVM). A deduplicação é **por ciclo agendado**, e um preço que cai abaixo do último aviso renotifica. O resultado de cada execução é gravado (`AlertRunRecorder`) e a tela mostra quando a verificação não rodou (catch-up após 2 h).

**Consequências.** Funciona sem conta nem servidor. Depende de o fabricante não matar alarmes (por isso o cartão de otimização de bateria). Notificações de e-mail/WhatsApp foram removidas: nunca tiveram interface.
