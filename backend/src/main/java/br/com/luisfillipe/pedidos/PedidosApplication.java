package br.com.luisfillipe.pedidos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import java.time.OffsetDateTime;
import java.util.*;

@SpringBootApplication
public class PedidosApplication {
 public static void main(String[] args){SpringApplication.run(PedidosApplication.class,args);}
}

class NotFoundException extends RuntimeException { NotFoundException(String message){super(message);} }
class ConflictException extends RuntimeException { ConflictException(String message){super(message);} }

@RestControllerAdvice
class ApiExceptionHandler {
 record ErrorBody(OffsetDateTime timestamp,int status,String error,String message,Map<String,String> validationErrors){}
 @ExceptionHandler(NotFoundException.class) ResponseEntity<ErrorBody> notFound(NotFoundException e){return body(HttpStatus.NOT_FOUND,e.getMessage(),Map.of());}
 @ExceptionHandler(ConflictException.class) ResponseEntity<ErrorBody> conflict(ConflictException e){return body(HttpStatus.CONFLICT,e.getMessage(),Map.of());}
 @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ErrorBody> validation(MethodArgumentNotValidException e){
  Map<String,String> errors=new LinkedHashMap<>(); e.getBindingResult().getFieldErrors().forEach(x->errors.putIfAbsent(x.getField(),x.getDefaultMessage()));
  return body(HttpStatus.BAD_REQUEST,"Um ou mais campos são inválidos.",errors);
 }
 @ExceptionHandler(HttpMessageNotReadableException.class) ResponseEntity<ErrorBody> unreadable(HttpMessageNotReadableException e){return body(HttpStatus.BAD_REQUEST,"Corpo da requisição inválido ou malformado.",Map.of());}
 @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<ErrorBody> integrity(DataIntegrityViolationException e){return body(HttpStatus.CONFLICT,"A operação viola uma regra de integridade dos dados.",Map.of());}
 private ResponseEntity<ErrorBody> body(HttpStatus s,String m,Map<String,String> errors){return ResponseEntity.status(s).body(new ErrorBody(OffsetDateTime.now(),s.value(),s.getReasonPhrase(),m,errors));}
}
