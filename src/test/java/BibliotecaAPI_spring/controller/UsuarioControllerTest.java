package BibliotecaAPI_spring.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import BibliotecaAPI_spring.DTO.UsuarioDTO;
import BibliotecaAPI_spring.exception.ConflitoException;
import BibliotecaAPI_spring.exception.NaoEncontradoException;
import BibliotecaAPI_spring.model.Usuario;
import BibliotecaAPI_spring.service.UsuarioService;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(UsuarioController.class)
class UsuarioControllerTest {

	@Autowired
	private MockMvc mvc;
	
	@Autowired
	private ObjectMapper mapper;
	
	@MockitoBean
	private UsuarioService service;
	
	private Usuario usuario;
	private Usuario usuario2;
	private UsuarioDTO dto;
	
	@BeforeEach
	void setUp() {
		usuario = new Usuario("joao", "joao@gmail.com");
		usuario.setId(1L);
		
		usuario2 = new Usuario("mario", "mario@gmail.com");
		usuario2.setId(2L);
		
		dto = new UsuarioDTO("Joao henrique", "joao@gmail.com");
	}
	
	@Test
	void testar200ParaListarUsuarios() throws Exception {
		//ARRANGE
		Pageable pageable = PageRequest.of(0, 10);
		Page<Usuario> pagina = new PageImpl<>(List.of(usuario, usuario2), pageable, 2);
		
		when(service.listarUsuarios(any(), any(Pageable.class))).thenReturn(pagina);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/usuarios"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.content.length()").value(2))
		.andExpect(jsonPath("$.content[0].nome").value("joao"))
		.andExpect(jsonPath("$.content[1].email").value("mario@gmail.com"));
	}
	
	@Test
	void testar200ParaListarVazio() throws Exception {
		//ARRANGE
		Pageable pageable = PageRequest.of(0, 10);
		Page<Usuario> pagina = new PageImpl<>(List.of(), pageable, 0);
		
		when(service.listarUsuarios(any(), any(Pageable.class))).thenReturn(pagina);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/usuarios"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.content.length()").value(0));
	}
	
	@Test
	void testar200ParaListarUsuariosComFiltroNome() throws Exception {
		//ARRANGE
		Pageable pageable = PageRequest.of(0, 10);
		Page<Usuario> pagina = new PageImpl<>(List.of(usuario), pageable, 1);
		
		when(service.listarUsuarios(eq("joao"), any(Pageable.class))).thenReturn(pagina);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/usuarios").param("nome", "joao"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.content[0].nome").value("joao"))
		.andExpect(jsonPath("$.content[0].email").value("joao@gmail.com"));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "   "})
	void testar400ParaListarUsuariosComFiltroInvalido(String nomeInvalido) throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(get("/v1/usuarios").param("nome", nomeInvalido))
		.andExpect(status().isBadRequest());
		verify(service, never()).listarUsuarios(any(), any(Pageable.class));
	}
	
	@Test
	void testar200ParaListarUsuariosComPaginacao() throws Exception {
		//ARRANGE
		Pageable pageable = PageRequest.of(1, 5);
		Page<Usuario> pagina = new PageImpl<>(List.of(usuario2), pageable, 6);
		
		when(service.listarUsuarios(any(), any(Pageable.class))).thenReturn(pagina);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/usuarios").param("page", "1").param("size", "5"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.content.length()").value(1))
		.andExpect(jsonPath("$.page.number").value(1))
		.andExpect(jsonPath("$.page.size").value(5))
		.andExpect(jsonPath("$.page.totalElements").value(6))
		.andExpect(jsonPath("$.page.totalPages").value(2));
		
		ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
		verify(service).listarUsuarios(any(), captor.capture());
		
		Assertions.assertEquals(1, captor.getValue().getPageNumber());
		Assertions.assertEquals(5, captor.getValue().getPageSize());
	}
	
	@Test
	void testar200ParaListarUsuariosComPaginacaoPadrao() throws Exception {
		//ARRANGE
		Page<Usuario> pagina = new PageImpl<>(List.of(usuario, usuario2));
		
		when(service.listarUsuarios(any(), any(Pageable.class))).thenReturn(pagina);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/usuarios"))
		.andExpect(status().isOk());
		
		ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
		verify(service).listarUsuarios(any(), captor.capture());
		
		Assertions.assertEquals(0, captor.getValue().getPageNumber());
		Assertions.assertEquals(5, captor.getValue().getPageSize());
		Assertions.assertEquals(Sort.Direction.ASC, captor.getValue().getSort().getOrderFor("email").getDirection());
	}
	
	@Test
	void testar200ParaListarUsuariosComSortCustomizado() throws Exception {
		//ARRANGE
		Page<Usuario> pagina = new PageImpl<>(List.of(usuario, usuario2));
		
		when(service.listarUsuarios(any(), any(Pageable.class))).thenReturn(pagina);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/usuarios").param("sort", "nome,desc"))
		.andExpect(status().isOk());
		
		ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
		verify(service).listarUsuarios(any(), captor.capture());
		
		Assertions.assertEquals(Sort.Direction.DESC, captor.getValue().getSort().getOrderFor("nome").getDirection());
	}
	
	@Test
	void testar200ParaBuscarID() throws Exception {
		//ARRANGE
		when(service.buscarID(usuario.getId())).thenReturn(usuario);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/usuarios/{id}", 1L))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.id").value(1))
		.andExpect(jsonPath("$.nome").value("joao"))
		.andExpect(jsonPath("$.email").value("joao@gmail.com"));
	}
	
	@Test
	void testar404ParaBuscarIDInexistente() throws Exception {
		//ARRANGE
		when(service.buscarID(999L)).thenThrow(new NaoEncontradoException("Usuário inexistente!"));
		
		//ACT + ASSERT
		mvc.perform(get("/v1/usuarios/{id}", 999L))
		.andExpect(status().isNotFound());
	}
	
	@Test
	void testar400ParaBuscarIDNaoNumerico() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(get("/v1/usuarios/{id}", "abc"))
		.andExpect(status().isBadRequest());
		verify(service, never()).buscarID(any());
	}
	
	@Test
	void testar201ParaCadastrarUsuario() throws Exception {
		//ARRANGE
		when(service.criarUsuario(any(UsuarioDTO.class))).thenReturn(usuario);
		
		//ACT + ASSERT
		mvc.perform(post("/v1/usuarios").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dto)))
		.andExpect(status().isCreated())
		.andExpect(jsonPath("$.nome").value("joao"))
		.andExpect(jsonPath("$.email").value("joao@gmail.com"));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "    "})
	void testar400ParaCadastrarUsuarioComCamposInvalidos(String invalido) throws Exception {
		//ARRANGE
		UsuarioDTO dtoInvalido = new UsuarioDTO(invalido, invalido);
		
		//ACT + ASSERT
		mvc.perform(post("/v1/usuarios").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoInvalido)))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarUsuario(any(UsuarioDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "    "})
	void testar400ParaCadastrarUsuarioComNomeInvalido(String nomeInvalido) throws Exception {
		//ARRANGE
		UsuarioDTO dtoInvalido = new UsuarioDTO(nomeInvalido, "diego@gmail.com");
		
		//ACT + ASSERT
		mvc.perform(post("/v1/usuarios").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoInvalido)))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarUsuario(any(UsuarioDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "    "})
	void testar400ParaCadastrarUsuarioComEmailInvalido(String emailInvalido) throws Exception {
		//ARRANGE
		UsuarioDTO dtoInvalido = new UsuarioDTO("diego", emailInvalido);
		
		//ACT + ASSERT
		mvc.perform(post("/v1/usuarios").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoInvalido)))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarUsuario(any(UsuarioDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"diegocom", "diego@", "@gmail.com", "diego@gmail", "di ego@gmail.com"})
	void testar400ParaCadastrarUsuarioComEmailMalFormatado(String MalFormatado) throws Exception {
		//ARRANGE
		UsuarioDTO dtoInvalido = new UsuarioDTO("diego", MalFormatado);
		
		//ACT + ASSERT
		mvc.perform(post("/v1/usuarios").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoInvalido)))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarUsuario(any(UsuarioDTO.class));
	}
	
	@Test
	void testar409ParaCadastrarUsuarioComEmailJaExistente() throws Exception {
		//ARRANGE
		UsuarioDTO dtoDuplicado = new UsuarioDTO("diego", "joao@gmail.com");
		
		when(service.criarUsuario(any(UsuarioDTO.class))).thenThrow(new ConflitoException("Esse email já pertence a uma pessoa!"));
		
		//ACT + ASSERT
		mvc.perform(post("/v1/usuarios").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoDuplicado)))
		.andExpect(status().isConflict());
		verify(service).criarUsuario(any(UsuarioDTO.class));
	}
	
	@Test
	void testar400ParaCadastrarUsuarioComBodyAusente() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(post("/v1/usuarios").contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarUsuario(any(UsuarioDTO.class));
	}
	
	@Test
	void testar415ParaCadastrarUsuarioComContentTypeInvalido() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(post("/v1/usuarios").contentType(MediaType.TEXT_PLAIN).content(mapper.writeValueAsString(dto)))
		.andExpect(status().isUnsupportedMediaType());
		verify(service, never()).criarUsuario(any(UsuarioDTO.class));
	}
	
	@Test
	void testar400ParaCadastrarUsuarioComJsonMalFormado() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(post("/v1/usuarios").contentType(MediaType.APPLICATION_JSON).content("{\"email\": "))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarUsuario(any(UsuarioDTO.class));
	}
	
	@Test
	void testar200ParaAtualizarUsuario() throws Exception {
		//ARRANGE
		UsuarioDTO dtoAtualizado = new UsuarioDTO("Joao henrique", "joaohenrique@gmail.com");
		Usuario usuarioAtualizado = new Usuario(dtoAtualizado.nome(), dtoAtualizado.email());
		usuarioAtualizado.setId(1L);
		
		when(service.atualizarUsuario(eq(1L), any(UsuarioDTO.class))).thenReturn(usuarioAtualizado);
		
		//ACT + ASSERT
		mvc.perform(put("/v1/usuarios/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.id").value(1))
		.andExpect(jsonPath("$.nome").value("Joao henrique"))
		.andExpect(jsonPath("$.email").value("joaohenrique@gmail.com"));
	}
	
	@Test
	void testar404ParaAtualizarComIDInexistente() throws Exception {
		//ARRANGE
		UsuarioDTO dtoAtualizado = new UsuarioDTO("Joao henrique", "joaohenrique@gmail.com");
		
		when(service.atualizarUsuario(eq(999L), any(UsuarioDTO.class))).thenThrow(new NaoEncontradoException("Usuário inexistente!"));
		
		//ACT + ASSERT
		mvc.perform(put("/v1/usuarios/{id}", 999L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isNotFound());
	}
	
	@Test
	void testar400ParaAtualizarUsuarioComIDNaoNumerico() throws Exception {
		//ARRANGE
		UsuarioDTO dtoAtualizado = new UsuarioDTO("Joao henrique", "joaohenrique@gmail.com");
		
		//ACT + ASSERT
		mvc.perform(put("/v1/usuarios/{id}", "abc").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarUsuario(any(), any(UsuarioDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "     "})
	void testar400ParaAtualizarUsuarioComCamposInvalidos(String invalido) throws Exception {
		//ARRANGE
		UsuarioDTO dtoAtualizado = new UsuarioDTO(invalido, invalido);
		
		//ACT + ASSERT
		mvc.perform(put("/v1/usuarios/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarUsuario(any(), any(UsuarioDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "    "})
	void testar400ParaAtualizarUsuarioComNomeInvalido(String nomeInvalido) throws Exception {
		//ARRANGE
		UsuarioDTO dtoAtualizado = new UsuarioDTO(nomeInvalido, "joaohenrique@gmail.com");
		
		//ACT + ASSERT
		mvc.perform(put("/v1/usuarios/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarUsuario(any(), any(UsuarioDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "    "})
	void testar400ParaAtualizarUsuarioComEmailInvalido(String emailInvalido) throws Exception {
		//ARRANGE
		UsuarioDTO dtoAtualizado = new UsuarioDTO("Joao henrique", emailInvalido);
		
		//ACT + ASSERT
		mvc.perform(put("/v1/usuarios/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarUsuario(any(), any(UsuarioDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"joaocom", "joao@", "@gmail.com", "joao@gmail", "jo ao@gmail.com"})
	void testar400ParaAtualizarUsuarioComEmailMalFormatado(String malFormatado) throws Exception {
		//ARRANGE
		UsuarioDTO dtoAtualizado = new UsuarioDTO("Joao henrique", malFormatado);
		
		//ACT + ASSERT
		mvc.perform(put("/v1/usuarios/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarUsuario(any(), any(UsuarioDTO.class));
	}
	
	@Test
	void testar409ParaAtualizarUsuarioComEmailJaPertencenteAOutroUsuario() throws Exception {
		//ARRANGE
		UsuarioDTO dtoDuplicado = new UsuarioDTO("Joao henrique", "mario@gmail.com");
		
		when(service.atualizarUsuario(eq(1L), any(UsuarioDTO.class))).thenThrow(new ConflitoException("Este email já pertence a outro usuário!"));
		
		//ACT + ASSERT
		mvc.perform(put("/v1/usuarios/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoDuplicado)))
		.andExpect(status().isConflict());
		verify(service).atualizarUsuario(any(), any(UsuarioDTO.class));
	}
	
	@Test
	void testar400ParaAtualizarUsuarioComBodyAusente() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(put("/v1/usuarios/{id}", 1L).contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarUsuario(any(), any(UsuarioDTO.class));
	}
	
	@Test
	void testar415ParaAtualizarUsuarioComContentTypeInvalido() throws Exception {
		//ARRANGE
		UsuarioDTO dtoAtualizado = new UsuarioDTO("Joao henrique", "joaohenrique@gmail.com");
		
		//ACT + ASSERT
		mvc.perform(put("/v1/usuarios/{id}", 1L).contentType(MediaType.TEXT_PLAIN).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isUnsupportedMediaType());
		verify(service, never()).atualizarUsuario(any(), any(UsuarioDTO.class));
	}
	
	@Test
	void testar400ParaAtualizarUsuarioComJsonMalFormado() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(put("/v1/usuarios/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content("{\"email\": "))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarUsuario(any(), any(UsuarioDTO.class));
	}
	
	@Test
	void testar204ParaRemoverUsuario() throws Exception {
		//ARRANGE
		doNothing().when(service).apagarUsuario(1L);
		
		//ACT + ASSERT
		mvc.perform(delete("/v1/usuarios/{id}", 1L))
		.andExpect(status().isNoContent());
		verify(service).apagarUsuario(1L);
	}
	
	@Test
	void testar404ParaRemoverUsuarioComIDInexistente() throws Exception {
		//ARRANGE
		doThrow(new NaoEncontradoException("Usuário inexistente!")).when(service).apagarUsuario(999L);
		
		//ACT + ASSERT
		mvc.perform(delete("/v1/usuarios/{id}", 999L))
		.andExpect(status().isNotFound());
	}
	
	@Test
	void testar400ParaRemoverUsuarioComIDNaoNumerico() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(delete("/v1/usuarios/{id}", "abc"))
		.andExpect(status().isBadRequest());
		verify(service, never()).apagarUsuario(any());
	}
}
