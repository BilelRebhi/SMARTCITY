package com.campusverse.smartmobility.service;

import jakarta.persistence.*;
import java.io.*;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

interface PhotoStore extends JpaRepository<IssuePhoto,Long> {}

@Entity
class IssuePhoto {
    @Id @GeneratedValue Long id;
    @Lob @Column(nullable=false) byte[] content;

    // Decode and rewrite the image so metadata and original filenames are never stored.
    static IssuePhoto from(byte[] data) {
        if (data.length > 2_000_000) throw new ResponseStatusException(PAYLOAD_TOO_LARGE);
        var reader=ImageIO.getImageReadersByFormatName("JPEG").next();
        try (var input=new MemoryCacheImageInputStream(new ByteArrayInputStream(data));
             var output=new ByteArrayOutputStream()) {
            reader.setInput(input,true,true);
            if (reader.getWidth(0)>1600 || reader.getHeight(0)>1600)
                throw new ResponseStatusException(BAD_REQUEST);
            if (!ImageIO.write(reader.read(0),"jpeg",output)) throw new ResponseStatusException(BAD_REQUEST);
            var photo=new IssuePhoto();
            photo.content=output.toByteArray();
            return photo;
        } catch (IOException | IllegalArgumentException ex) {
            throw new ResponseStatusException(BAD_REQUEST);
        } finally { reader.dispose(); }
    }
}
