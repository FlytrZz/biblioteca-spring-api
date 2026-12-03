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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

import BibliotecaAPI_spring.DTO.LivroDTO;
import BibliotecaAPI_spring.exception.ConflitoException;
import BibliotecaAPI_spring.exception.NaoEncontradoException;
import BibliotecaAPI_spring.model.Livro;
import BibliotecaAPI_spring.service.LivroService;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(LivroController.class)
class LivroControllerTest {

	@MockitoBean
	private LivroService service;
	
	@Autowired
	private MockMvc mvc;
	
	@Autowired
	private ObjectMapper mapper;
	
	private Livro livro;
	private LivroDTO dto;
	private Livro livro2;
	
	@BeforeEach
	void setUp() {
		livro = new Livro("O Pequeno Principe","Johnathan Berls", "978-3-16-148410-0", 4);
		livro.setId(1L);
		dto = new LivroDTO("O Capital", "Karl Marx", "825-2-23-896721-3", 3);
		
		livro2 = new Livro("O Fim","Michael Jonas", "345-3-16-148410-0", 2);
	}
	
	@Test
	void testar200ParaListarLivros() throws Exception {
		//ARRANGE
		Pageable pageable = PageRequest.of(0, 10);
		Page<Livro> pagina = new PageImpl<>(List.of(livro, livro2), pageable, 2);
		
		when(service.listarLivros(any(), any(Pageable.class))).thenReturn(pagina);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/livros"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.content.length()").value(2))
		.andExpect(jsonPath("$.content[0].titulo").value("O Pequeno Principe"))
		.andExpect(jsonPath("$.content[1].autor").value("Michael Jonas"));
	}
	
	@Test
	void testar200ParaListarVazio() throws Exception {
		//ARRANGE
		Pageable pageable = PageRequest.of(0, 10);
		Page<Livro> pagina = new PageImpl<>(List.of(), pageable, 0);
		
		when(service.listarLivros(any(), any(Pageable.class))).thenReturn(pagina);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/livros"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.content.length()").value(0));
	}

	@Test
	void testar200ParaListarLivrosComFiltroAutor() throws Exception {
		//ARRANGE
		Pageable pageable = PageRequest.of(0, 10);
		Page<Livro> pagina = new PageImpl<>(List.of(livro), pageable, 1);
		
		when(service.listarLivros(eq("Johnathan Berls"), any(Pageable.class))).thenReturn(pagina);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/livros").param("autor", "Johnathan Berls"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.content.length()").value(1))
		.andExpect(jsonPath("$.content[0].titulo").value("O Pequeno Principe"));
		verify(service).listarLivros(eq("Johnathan Berls"), any());
	}
	
	@Test
	void testar400ParaListarLivrosComFiltroInvalido() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(get("/v1/livros").param("autor", " "))
		.andExpect(status().isBadRequest());
		verify(service, never()).listarLivros(any(), any(Pageable.class));
	}
	
	@Test
	void testar200ParaListarLivrosComPaginacao() throws Exception {
		//ARRANGE
		Pageable pageable = PageRequest.of(1, 5);
		Page<Livro> pagina = new PageImpl<>(List.of(livro2), pageable, 6);
		
		when(service.listarLivros(any(), any(Pageable.class))).thenReturn(pagina);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/livros").param("page", "1").param("size", "5"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.content.length()").value(1))
		.andExpect(jsonPath("$.page.number").value(1))
		.andExpect(jsonPath("$.page.size").value(5))
		.andExpect(jsonPath("$.page.totalElements").value(6))
		.andExpect(jsonPath("$.page.totalPages").value(2));
		
		ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
		verify(service).listarLivros(any(), captor.capture());
		
		Assertions.assertEquals(1, captor.getValue().getPageNumber());
		Assertions.assertEquals(5, captor.getValue().getPageSize());
	}
	
	@Test
	void testar200ParaListarLivrosComPaginacaoPadrao() throws Exception {
		//ARRANGE
		Page<Livro> pagina = new PageImpl<>(List.of(livro, livro2));
		
		when(service.listarLivros(any(), any(Pageable.class))).thenReturn(pagina);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/livros"))
		.andExpect(status().isOk());
		
		ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
		verify(service).listarLivros(any(), captor.capture());
		
		Assertions.assertEquals(0, captor.getValue().getPageNumber());
		Assertions.assertEquals(10, captor.getValue().getPageSize());
		Assertions.assertEquals(Sort.Direction.ASC, captor.getValue().getSort().getOrderFor("titulo").getDirection());
	}
	
	@Test
	void testar200ParaListarLivrosComSortCustomizado() throws Exception {
		//ARRANGE
		Page<Livro> pagina = new PageImpl<>(List.of(livro, livro2));
		
		when(service.listarLivros(any(), any(Pageable.class))).thenReturn(pagina);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/livros").param("sort", "autor,desc"))
		.andExpect(status().isOk());
		
		ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
		verify(service).listarLivros(any(), captor.capture());
		
		Assertions.assertEquals(Sort.Direction.DESC, captor.getValue().getSort().getOrderFor("autor").getDirection());
	}
	
	@Test
	void testar200ParaBuscarID() throws Exception {
		//ARRANGE
		when(service.buscarID(livro.getId())).thenReturn(livro);
		
		//ACT + ASSERT
		mvc.perform(get("/v1/livros/{id}", livro.getId()))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.id").value(1))
		.andExpect(jsonPath("$.titulo").value(livro.getTitulo()))
		.andExpect(jsonPath("$.autor").value(livro.getAutor()))
		.andExpect(jsonPath("$.isbn").value(livro.getIsbn()))
		.andExpect(jsonPath("$.quantidadeDisponivel").value(4));
	}
	
	@Test
	void testar404ParaBuscarIDInexistente() throws Exception {
		//ARRANGE
		when(service.buscarID(999L)).thenThrow(new NaoEncontradoException("Livro inexistente!"));
		
		//ACT + ASSERT
		mvc.perform(get("/v1/livros/{id}", 999L))
		.andExpect(status().isNotFound());
	}
	
	@Test
	void testar400ParaBuscarIDNaoNumerico() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(get("/v1/livros/{id}", "abc"))
		.andExpect(status().isBadRequest());
		verify(service, never()).buscarID(any());
	}
	
	@Test
	void testar201ParaCadastrarLivro() throws Exception {
		//ARRANGE
		when(service.criarLivro(any(LivroDTO.class))).thenReturn(livro);
		
		//ACT + ASSERT
		mvc.perform(post("/v1/livros").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dto)))
		.andExpect(status().isCreated())
		.andExpect(jsonPath("$.titulo").value("O Pequeno Principe"))
		.andExpect(jsonPath("$.autor").value("Johnathan Berls"))
		.andExpect(jsonPath("$.isbn").value("978-3-16-148410-0"))
		.andExpect(jsonPath("$.quantidadeDisponivel").value(4));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "    "})
	void testar400ParaCadastrarLivroComCamposInvalidos(String invalido) throws Exception {
		//ARRANGE
		LivroDTO dtoInvalido = new LivroDTO(invalido, invalido, "8252238967213", -3);
		
		//ACT + ASSERT
		mvc.perform(post("/v1/livros").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoInvalido)))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarLivro(any(LivroDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "    "})
	void testar400ParaCadastrarLivroComTituloInvalido(String tituloInvalido) throws Exception {
		//ARRANGE
		LivroDTO dtoInvalido = new LivroDTO(tituloInvalido, "Karl Marx", "825-2-23-896721-3", 3);
		
		//ACT + ASSERT
		mvc.perform(post("/v1/livros").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoInvalido)))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarLivro(any(LivroDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "    "})
	void testar400ParaCadastrarLivroComAutorInvalido(String autorInvalido) throws Exception {
		//ARRANGE
		LivroDTO dtoInvalido = new LivroDTO("O Capital", autorInvalido, "825-2-23-896721-3", 3);
		
		//ACT + ASSERT
		mvc.perform(post("/v1/livros").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoInvalido)))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarLivro(any(LivroDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "    "})
	void testar400ParaCadastrarLivroComIsbnInvalido(String isbnInvalido) throws Exception {
		//ARRANGE
		LivroDTO dtoInvalido = new LivroDTO("O Capital", "Karl Marx", isbnInvalido, 3);
		
		//ACT + ASSERT
		mvc.perform(post("/v1/livros").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoInvalido)))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarLivro(any(LivroDTO.class));
	}
	
	@Test
	void testar409ParaCadastrarLivroComIsbnQueJaExiste() throws Exception {
		//ARRANGE
		LivroDTO dtoDuplicado = new LivroDTO("O Capital", "Karl Marx", "978-3-16-148410-0", 3);
		
		when(service.criarLivro(any(LivroDTO.class))).thenThrow(new ConflitoException("Esse ISBN já pertence há algum livro que já está cadastrado!"));
		
		//ACT + ASSERT
		mvc.perform(post("/v1/livros").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoDuplicado)))
		.andExpect(status().isConflict());
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"825223", "8252238967213", "8252238 967213"})
	void testar400ParaCadastrarLivroComIsbnMalFormatado(String malFormatado) throws Exception {
		//ARRANGE
		LivroDTO dtoInvalido = new LivroDTO("O Capital", "Karl Marx", malFormatado, 3);
		
		//ACT + ASSERT
		mvc.perform(post("/v1/livros").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoInvalido)))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarLivro(any(LivroDTO.class));
	}
	
	@Test
	void testar400ParaCadastrarLivroComQuantidadeNegativa() throws Exception {
		//ARRANGE
		LivroDTO dtoInvalido = new LivroDTO("O Capital", "Karl Marx", "825-2-23-896721-3", -3);
		
		//ACT + ASSERT
		mvc.perform(post("/v1/livros").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoInvalido)))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarLivro(any(LivroDTO.class));
	}
	
	@Test
	void testar400ParaCadastrarLivroComQuantidadeZero() throws Exception {
		//ARRANGE
		LivroDTO dtoInvalido = new LivroDTO("O Capital", "Karl Marx", "825-2-23-896721-3", 0);
		
		//ACT + ASSERT
		mvc.perform(post("/v1/livros").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoInvalido)))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarLivro(any(LivroDTO.class));
	}
	
	@Test
	void testar400ParaCadastrarLivroComBodyAusente() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(post("/v1/livros").contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarLivro(any(LivroDTO.class));
	}
	
	@Test
	void testar415ParaCadastrarLivroComContentTypeInvalido() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(post("/v1/livros").contentType(MediaType.TEXT_PLAIN).content(mapper.writeValueAsString(dto)))
		.andExpect(status().isUnsupportedMediaType());
		verify(service, never()).criarLivro(any(LivroDTO.class));
	}
	
	@Test
	void testar400ParaCadastrarLivroComJsonMalFormado() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(post("/v1/livros").contentType(MediaType.APPLICATION_JSON).content("{\"titulo\": "))
		.andExpect(status().isBadRequest());
		verify(service, never()).criarLivro(any(LivroDTO.class));
	}
	
	@Test
	void testar200ParaAtualizarLivro() throws Exception {
		//ARRANGE
		LivroDTO dtoAtualizado = new LivroDTO("O Manifesto Comunista", "Karl Marx", "825-2-23-896721-3", 3);
		Livro livroAtualizado = new Livro(dtoAtualizado.titulo(), dtoAtualizado.autor(), dtoAtualizado.isbn(), dtoAtualizado.quantidadeDisponivel());
		livroAtualizado.setId(2L);
		
		when(service.atualizarLivro(eq(2L), any(LivroDTO.class))).thenReturn(livroAtualizado);
		
		//ACT + ASSERT
		mvc.perform(put("/v1/livros/{id}", 2L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.id").value(2))
		.andExpect(jsonPath("$.titulo").value("O Manifesto Comunista"))
		.andExpect(jsonPath("$.autor").value("Karl Marx"))
		.andExpect(jsonPath("$.isbn").value("825-2-23-896721-3"))
		.andExpect(jsonPath("$.quantidadeDisponivel").value(3));
	}
	
	@Test
	void testar404ParaAtualizarLivroComIdInexistente() throws Exception {
		//ARRANGE
		LivroDTO dtoAtualizado = new LivroDTO("O Manifesto Comunista", "Karl Marx", "825-2-23-896721-3", 3);
		
		when(service.atualizarLivro(eq(999L), any(LivroDTO.class))).thenThrow(new NaoEncontradoException("Livro inexistente!"));
		
		//ACT + ASSERT
		mvc.perform(put("/v1/livros/{id}", 999L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isNotFound());
	}
	
	@Test
	void testar400ParaAtualizarLivroComIdNaoNumerico() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(put("/v1/livros/{id}", "abc").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dto)))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarLivro(any(), any(LivroDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "      "})
	void testar400ParaAtualizarLivroComCamposInvalidos(String invalido) throws Exception {
		//ARRANGE
		LivroDTO dtoInvalido = new LivroDTO(invalido, invalido, "8252238967213", -3);
		
		//ACT + ASSERT
		mvc.perform(put("/v1/livros/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoInvalido)))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarLivro(eq(1L), any(LivroDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "      "})
	void testar400ParaAtualizarLivroComTituloInvalido(String tituloInvalido) throws Exception {
		//ARRANGE
		LivroDTO dtoAtualizado = new LivroDTO(tituloInvalido, "Karl Marx", "825-2-23-896721-3", 3);
		
		//ACT + ASSERT
		mvc.perform(put("/v1/livros/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarLivro(any(), any(LivroDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "      "})
	void testar400ParaAtualizarLivroComAutorInvalido(String autorInvalido) throws Exception {
		//ARRANGE
		LivroDTO dtoAtualizado = new LivroDTO("O Capital", autorInvalido, "825-2-23-896721-3", 3);
		
		//ACT + ASSERT
		mvc.perform(put("/v1/livros/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarLivro(any(), any(LivroDTO.class));
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"", " ", "      "})
	void testar400ParaAtualizarLivroComIsbnInvalido(String isbnInvalido) throws Exception {
		//ARRANGE
		LivroDTO dtoAtualizado = new LivroDTO("O Capital", "Karl Marx", isbnInvalido, 3);
		
		//ACT + ASSERT
		mvc.perform(put("/v1/livros/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarLivro(any(), any(LivroDTO.class));
	}
	
	@Test
	void testar409ParaAtualizarLivroComIsbnPertencenteOutroLivro() throws Exception {
		//ARRANGE
		LivroDTO dtoDuplicado = new LivroDTO("O Capital", "Karl Marx", "978-3-16-148410-0", 3);
		
		when(service.atualizarLivro(eq(1L), any(LivroDTO.class))).thenThrow(new ConflitoException("Esse ISBN já pertence há outro livro!"));
		
		//ACT + ASSERT
		mvc.perform(put("/v1/livros/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoDuplicado)))
		.andExpect(status().isConflict());
	}
	
	@ParameterizedTest
	@ValueSource(strings = {"825223", "8252238967213", "8252238 967213"})
	void testar400ParaAtualizarLivroComIsbnMalFormatado(String malFormatado) throws Exception {
		//ARRANGE
		LivroDTO dtoAtualizado = new LivroDTO("O Capital", "Karl Marx", malFormatado, 3);
		
		//ACT + ASSERT
		mvc.perform(put("/v1/livros/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarLivro(any(), any(LivroDTO.class));
	}
	
	@Test
	void testar400ParaAtualizarLivroComQuantidadeNegativa() throws Exception {
		//ARRANGE
		LivroDTO dtoAtualizado = new LivroDTO("O Capital", "Karl Marx", "978-3-16-148410-0", -3);
		
		//ACT + ASSERT
		mvc.perform(put("/v1/livros/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarLivro(any(), any(LivroDTO.class));
	}
	
	@Test
	void testar400ParaAtualizarLivroComQuantidadeZero() throws Exception {
		//ARRANGE
		LivroDTO dtoAtualizado = new LivroDTO("O Capital", "Karl Marx", "978-3-16-148410-0", 0);
		
		//ACT + ASSERT
		mvc.perform(put("/v1/livros/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarLivro(any(), any(LivroDTO.class));
	}
	
	@Test
	void testar400ParaAtualizarLivroComBodyAusente() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(put("/v1/livros/{id}", 1L).contentType(MediaType.APPLICATION_JSON))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarLivro(any(), any(LivroDTO.class));
	}
	
	@Test
	void testar415ParaAtualizarLivroComContentTypeInvalido() throws Exception {
		//ARRANGE + ACT + ASSERT
		LivroDTO dtoAtualizado = new LivroDTO("O Capital", "Karl Marx", "978-3-16-148410-0", 3);
		
		mvc.perform(put("/v1/livros/{id}", 1L).contentType(MediaType.TEXT_PLAIN).content(mapper.writeValueAsString(dtoAtualizado)))
		.andExpect(status().isUnsupportedMediaType());
		verify(service, never()).atualizarLivro(eq(1L), any(LivroDTO.class));
	}
	
	@Test
	void testar400ParaAtualizarLivroComJsonMalFormado() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(put("/v1/livros/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\": "))
		.andExpect(status().isBadRequest());
		verify(service, never()).atualizarLivro(eq(1L), any(LivroDTO.class));
	}
	
	@Test
	void testar204ParaRemoverLivro() throws Exception {
		//ARRANGE
		doNothing().when(service).apagarLivro(livro.getId());
		
		//ACT + ASSERT
		mvc.perform(delete("/v1/livros/{id}", livro.getId()))
		.andExpect(status().isNoContent());
		verify(service).apagarLivro(livro.getId());
	}
	
	@Test
	void testar404ParaRemoverLivroComIdInexistente() throws Exception {
		//ARRANGE
		doThrow(new NaoEncontradoException("Livro inexistente!")).when(service).apagarLivro(999L);
		
		//ACT + ASSERT
		mvc.perform(delete("/v1/livros/{id}", 999L))
		.andExpect(status().isNotFound());
	}
	
	@Test
	void testar400ParaRemoverLivroComIdNaoNumerico() throws Exception {
		//ARRANGE + ACT + ASSERT
		mvc.perform(delete("/v1/livros/{id}", "abc"))
		.andExpect(status().isBadRequest());
		verify(service, never()).apagarLivro(any());
	}
}
