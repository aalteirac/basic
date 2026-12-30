package com.example.pictures.picture;

import com.example.pictures.upstream.DownloadedImage;
import com.example.pictures.upstream.ImageClient;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;

@Service
public class PictureService {

    private final ImageClient imageClient;
    private final PictureRepository repository;

    public PictureService(ImageClient imageClient, PictureRepository repository) {
        this.imageClient = imageClient;
        this.repository = repository;
    }

    public List<Picture> fetchAndSave(Animal animal, int count) {
        // Download everything first, so a failed download leaves the database untouched.
        List<DownloadedImage> images = Stream.generate(() -> imageClient.fetch(animal)).limit(count).toList();
        return repository.saveAll(animal, images);
    }

    public PictureContent latest(Animal animal) {
        return repository.findLatest(animal).orElseThrow(() -> new PictureNotFoundException(animal));
    }
}
