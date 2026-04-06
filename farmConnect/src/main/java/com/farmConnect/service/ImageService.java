package com.farmConnect.service;

import com.farmConnect.model.ImageFile;
import com.farmConnect.repository.ImageFileRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Optional;

@Service
public class ImageService {

    @Autowired
    private ImageFileRepository imageFileRepository;

    @Transactional
    public Long uploadImage(MultipartFile file) throws IOException {
        ImageFile imageFile = new ImageFile(
                file.getOriginalFilename(),
                file.getContentType(),
                file.getBytes());
        ImageFile savedFile = imageFileRepository.save(imageFile);
        return savedFile.getId();
    }

    @Transactional(readOnly = true)
    public ImageFile getImage(Long id) {
        return imageFileRepository.findById(id).orElse(null);
    }
}
