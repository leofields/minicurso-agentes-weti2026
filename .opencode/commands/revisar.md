---
description: Revisa um diff (padrão: alterações não commitadas)
agent: revisor
---
Revise as alterações abaixo deste projeto. Procure, em ordem de prioridade:
bugs, problemas de segurança, dados pessoais expostos, falta de testes, desvios das
convenções do AGENTS.md. Para cada achado: severidade, arquivo:linha, problema e sugestão.
Se não houver problemas relevantes, diga isso. Não invente achados.

Resumo:
!`git diff --stat $ARGUMENTS`

Diff:
!`git diff $ARGUMENTS`
