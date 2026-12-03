# 📚 Biblioteca API

API REST para gerenciamento de uma biblioteca: cadastro de **livros** e **usuários** e controle de **empréstimos**, com regras de negócio, validações, paginação e tratamento global de erros.

Projeto desenvolvido com **Java 25** e **Spring Boot 4**, com persistência em **MySQL**.

---

## ✨ Funcionalidades

- CRUD completo de **livros** e **usuários**
- Registro de **empréstimos** e **devoluções**, com atualização automática do estoque do livro
- Listagem **paginada e ordenável** em todos os recursos
- Filtros de busca: livros por autor, usuários por nome, empréstimos por status
- **Validação** de entrada com Bean Validation (ISBN, e-mail, campos obrigatórios)
- **Tratamento global de exceções** com resposta de erro padronizada
- Suíte de testes automatizados (testes de controller com `MockMvc` e de service com Mockito)

## 📏 Regras de negócio

- O **ISBN** de cada livro é único e deve seguir o formato `000-0-00-000000-0`
- O **e-mail** de cada usuário é único
- Um empréstimo só pode ser criado se o livro tiver **exemplares disponíveis**
- Cada usuário pode ter no máximo **3 empréstimos ativos** ao mesmo tempo
- Ao emprestar, a quantidade disponível do livro **diminui em 1**; ao devolver, **aumenta em 1**
- Um empréstimo já devolvido não pode ser devolvido novamente
- Um empréstimo **ativo** não pode ser apagado; é preciso registrar a devolução antes

## 🛠️ Tecnologias

| Categoria | Tecnologia |
| --- | --- |
| Linguagem | Java 25 |
| Framework | Spring Boot 4.2.0 (Web MVC) |
| Persistência | Spring Data JPA / Hibernate |
| Banco de dados | MySQL |
| Validação | Spring Boot Starter Validation |
| Build | Maven (Maven Wrapper incluso) |
| Testes | JUnit 5, Mockito, MockMvc |
| Infra local | Docker Compose |

## 🗂️ Estrutura do projeto

```
src/main/java/BibliotecaAPI_spring
├── controller    # Endpoints REST
├── service       # Regras de negócio
├── repository    # Acesso a dados (Spring Data JPA)
├── model         # Entidades JPA (Livro, Usuario, Emprestimo, Status)
├── DTO           # Objetos de entrada com validação
└── exception     # Exceções customizadas e handler global
```

## ✅ Pré-requisitos

- **JDK 25**
- **MySQL** em execução (ou Docker, para subir um com o `compose.yaml`)
- Não precisa instalar o Maven: o projeto usa o Maven Wrapper (`mvnw`)

## 🚀 Como rodar

### 1. Clone o repositório

```bash
git clone https://github.com/<seu-usuario>/biblioteca-spring-api.git
cd biblioteca-spring-api
```

### 2. Suba um banco MySQL

Se você já tem um MySQL local, pule para o próximo passo. Caso contrário, dá pra usar o Docker:

```bash
docker run -d --name biblioteca-mysql \
  -e MYSQL_ROOT_PASSWORD=senha_root \
  -e MYSQL_USER=biblioteca \
  -e MYSQL_PASSWORD=senha_user \
  -e MYSQL_DATABASE=biblioteca \
  -p 3306:3306 \
  mysql:latest
```

> O projeto também tem um `compose.yaml` com um serviço MySQL, mas a integração automática do Spring com o Docker Compose vem **desativada** (`spring.docker.compose.enabled=false`). Por isso o caminho mais simples é configurar as variáveis de ambiente abaixo.

### 3. Configure as variáveis de ambiente

A aplicação lê a conexão com o banco por variáveis de ambiente:

| Variável | Descrição | Exemplo |
| --- | --- | --- |
| `DB_HOST` | Host do MySQL | `localhost` |
| `DB_DATABASE` | Nome do banco | `biblioteca` |
| `DB_USER` | Usuário do banco | `biblioteca` |
| `DB_PASSWORD` | Senha do usuário | `senha_user` |

**Linux / macOS**

```bash
export DB_HOST=localhost
export DB_DATABASE=biblioteca
export DB_USER=biblioteca
export DB_PASSWORD=senha_user
```

**Windows (PowerShell)**

```powershell
$env:DB_HOST="localhost"
$env:DB_DATABASE="biblioteca"
$env:DB_USER="biblioteca"
$env:DB_PASSWORD="senha_user"
```

As tabelas são criadas e atualizadas automaticamente pelo Hibernate (`ddl-auto=update`).

### 4. Execute a aplicação

```bash
./mvnw spring-boot:run
```

No Windows: `mvnw.cmd spring-boot:run`

A API fica disponível em **http://localhost:8080**.

## 🧪 Testes

```bash
./mvnw test
```

Os testes usam mocks (Mockito / `@MockitoBean`), então **não exigem banco de dados** para rodar os testes de controller e service.

## 📡 Endpoints

Base URL: `http://localhost:8080/v1`

### Livros — `/v1/livros`

| Método | Rota | Descrição |
| --- | --- | --- |
| `GET` | `/v1/livros` | Lista livros (paginado, ordenado por `titulo`). Filtro opcional: `?autor=` |
| `GET` | `/v1/livros/{id}` | Busca um livro por ID |
| `POST` | `/v1/livros` | Cadastra um livro |
| `PUT` | `/v1/livros/{id}` | Atualiza um livro |
| `DELETE` | `/v1/livros/{id}` | Remove um livro |

### Usuários — `/v1/usuarios`

| Método | Rota | Descrição |
| --- | --- | --- |
| `GET` | `/v1/usuarios` | Lista usuários (paginado, ordenado por `email`). Filtro opcional: `?nome=` |
| `GET` | `/v1/usuarios/{id}` | Busca um usuário por ID |
| `POST` | `/v1/usuarios` | Cadastra um usuário |
| `PUT` | `/v1/usuarios/{id}` | Atualiza um usuário |
| `DELETE` | `/v1/usuarios/{id}` | Remove um usuário |

### Empréstimos — `/v1/emprestimos`

| Método | Rota | Descrição |
| --- | --- | --- |
| `GET` | `/v1/emprestimos` | Lista empréstimos (paginado, ordenado por `status`). Filtro opcional: `?status=ATIVO\|DEVOLVIDO\|ATRASADO` |
| `GET` | `/v1/emprestimos/{id}` | Busca um empréstimo por ID |
| `POST` | `/v1/emprestimos` | Registra um novo empréstimo |
| `PATCH` | `/v1/emprestimos/{id}/devolucao` | Registra a devolução |
| `DELETE` | `/v1/emprestimos/{id}` | Remove um empréstimo (apenas se não estiver ativo) |

### Paginação

Todas as listagens aceitam os parâmetros padrão do Spring Data:

| Parâmetro | Descrição | Padrão |
| --- | --- | --- |
| `page` | Número da página (começa em 0) | `0` |
| `size` | Itens por página | `10` (livros), `5` (usuários e empréstimos) |
| `sort` | Campo e direção, ex.: `sort=titulo,desc` | varia por recurso |

## 📨 Exemplos de uso

### Cadastrar um livro

```bash
curl -X POST http://localhost:8080/v1/livros \
  -H "Content-Type: application/json" \
  -d '{
    "titulo": "Dom Casmurro",
    "autor": "Machado de Assis",
    "isbn": "978-8-53-590101-0",
    "quantidadeDisponivel": 5
  }'
```

### Cadastrar um usuário

```bash
curl -X POST http://localhost:8080/v1/usuarios \
  -H "Content-Type: application/json" \
  -d '{
    "nome": "Maria Silva",
    "email": "maria@email.com"
  }'
```

### Registrar um empréstimo

```bash
curl -X POST http://localhost:8080/v1/emprestimos \
  -H "Content-Type: application/json" \
  -d '{
    "idLivro": 1,
    "idUsuario": 1,
    "dataPrevistaDevolucao": "2026-12-20"
  }'
```

### Registrar a devolução

```bash
curl -X PATCH http://localhost:8080/v1/emprestimos/1/devolucao
```

### Buscar livros por autor (com paginação)

```bash
curl "http://localhost:8080/v1/livros?autor=machado&page=0&size=10"
```

## ⚠️ Tratamento de erros

Os erros de negócio seguem um formato padronizado:

```json
{
  "codigo": 409,
  "mensagem": "O livro não tem mais exemplares disponiveis!",
  "data": "2026-12-03T19:30:00"
}
```

| Status | Quando acontece |
| --- | --- |
| `400 Bad Request` | Dados inválidos (validação), propriedade de ordenação inexistente ou parâmetro com tipo inválido |
| `404 Not Found` | Livro, usuário ou empréstimo não encontrado |
| `409 Conflict` | Violação de regra de negócio (sem estoque, limite de empréstimos, e-mail duplicado, devolução repetida etc.) |

## 🗃️ Modelo de dados

```
Usuario (id, nome, email*)
Livro (id, titulo, autor, isbn*, quantidadeDisponivel)
Emprestimo (id, livro → Livro, usuario → Usuario,
            dataEmprestimo, dataPrevistaDevolucao, dataDevolucao, status)

* valor único
Status: ATIVO | DEVOLVIDO | ATRASADO
```

## 👨‍💻 Autor

Feito por **João Henrique** ([@FlytrZz](https://github.com/FlytrZz)).
