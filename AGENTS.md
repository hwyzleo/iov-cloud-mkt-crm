# SPEC-Driven Development 约束文档
- 参考 Notion Page ID: 37d0ec7a4b9280bd8c84c922f57f6d3e

# 全局研发环境与行为准则
- 参考 Notion Page ID: 37d0ec7a4b928005aee8d863af5b2518

# 开源车联网研发与行为准则
- 参考 Notion Page ID: 37d0ec7a4b92802d8915c7c310e24486

# 当前项目需求文档
- 参考 Notion Page ID: 6720ec7a4b92837fa7c78192fd9cb4b5
- 变更记录 Notion Page ID: cd80ec7a4b928231a326019ab5117a57

# 当前项目设计文档
- 参考 Notion Page ID: dc50ec7a4b9282c0a13b01d55f5d1ccf
- 变更记录 Notion Page ID: 2000ec7a4b928237851981d609dba46e

# 当前项目系统架构文档
- 参考 Notion Page ID: b230ec7a4b9282878f23019192e8a32a

# 当前项目功能架构文档
- 参考 Notion Page ID: c460ec7a4b9282219537018d04b1d93b

# 当前项目数据库文档
- 参考 Notion Page ID: b300ec7a4b928326b7f80146cac4965f

# 当前项目错误码文档
- 参考 Notion Page ID: 2560ec7a4b928314b47c813aa464a05a

# graphify

This project has a graphify knowledge graph at graphify-out/.

Rules:
- Before answering architecture or codebase questions, read graphify-out/GRAPH_REPORT.md for god nodes and community structure
- If graphify-out/wiki/index.md exists, navigate it instead of reading raw files
- For cross-module "how does X relate to Y" questions, prefer `graphify query "<question>"`, `graphify path "<A>" "<B>"`, or `graphify explain "<concept>"` over grep — these traverse the graph's EXTRACTED + INFERRED edges instead of scanning files
- After modifying code files in this session, run `graphify update .` to keep the graph current (AST-only, no API cost)
