package com.example.pictures.api;

import com.example.pictures.picture.Animal;
import com.example.pictures.picture.Picture;
import com.example.pictures.picture.PictureContent;
import com.example.pictures.picture.PictureService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pictures")
public class PictureController {

    private final PictureService service;

    public PictureController(PictureService service) {
        this.service = service;
    }

    // Requiring JSON stops other websites from triggering this with a plain HTML form.
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public List<Picture> fetch(@Valid @RequestBody FetchRequest request) {
        return service.fetchAndSave(Animal.parse(request.animal()), request.count());
    }

    @GetMapping("/{animal}/latest")
    public ResponseEntity<byte[]> latest(@PathVariable String animal) {
        PictureContent picture = service.latest(Animal.parse(animal));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(picture.contentType()))
                .cacheControl(CacheControl.noStore())
                .header("X-Picture-Id", String.valueOf(picture.id()))
                .body(picture.data());
    }
}
