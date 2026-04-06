package com.farmConnect.controller;

import com.farmConnect.model.ImageFile;
import com.farmConnect.service.ImageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api/images")
public class ImageController {

    @Autowired
    private ImageService imageService;

    @PostMapping("/upload")
    public ResponseEntity<Map<String, Long>> uploadImage(@RequestParam("file") MultipartFile file) {
        try {
            Long imageId = imageService.uploadImage(file);
            return ResponseEntity.ok(Collections.singletonMap("imageId", imageId));
        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> getImage(@PathVariable Long id) {
        ImageFile imageFile = imageService.getImage(id);
        if (imageFile != null) {
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(imageFile.getType()))
                    .body(imageFile.getImageData());
        }
        return ResponseEntity.notFound().build();
    }
}
