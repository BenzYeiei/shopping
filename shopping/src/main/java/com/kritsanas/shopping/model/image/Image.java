package com.kritsanas.shopping.model.image;

import com.kritsanas.shopping.model.common.BaseModel;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "images")
public class Image extends BaseModel {

    @Column(name = "filename")
    private String filename;

    @Column(name = "content_type")
    private String contentType;

    @Lob
    @Column(name = "data", columnDefinition = "BYTEA")
    private byte[] data;

    @Column(name = "width")
    private Integer width;

    @Column(name = "height")
    private Integer height;
}
