package com.fun.Shopyra.Service;


import com.fun.Shopyra.DTO.CategoryDto;
import com.fun.Shopyra.Exception.DuplicateResourceException;
import com.fun.Shopyra.Exception.ResourceNotFoundException;
import com.fun.Shopyra.Models.Category;
import com.fun.Shopyra.Repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ModelMapper modelMapper;

    @Transactional(readOnly = true)
    public List<CategoryDto.CategoryResponse> getAllCategories() {
        return categoryRepository.findByParentIsNull()
                .stream().map(this::toDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CategoryDto.CategoryResponse getCategoryById(Long id) {
        return toDto(findById(id));
    }

    @Transactional
    public CategoryDto.CategoryResponse createCategory(CategoryDto.CreateRequest request) {
        if (categoryRepository.findBySlug(request.getSlug()).isPresent()) {
            throw new DuplicateResourceException("Category slug already exists: " + request.getSlug());
        }

        Category category = Category.builder()
                .name(request.getName())
                .slug(request.getSlug())
                .description(request.getDescription())
                .build();

        if (request.getParentId() != null) {
            Category parent = findById(request.getParentId());
            category.setParent(parent);
        }

        return toDto(categoryRepository.save(category));
    }

    @Transactional
    public CategoryDto.CategoryResponse updateCategory(Long id, CategoryDto.UpdateRequest request) {
        Category category = findById(id);

        if (request.getName() != null) category.setName(request.getName());
        if (request.getDescription() != null) category.setDescription(request.getDescription());
        if (request.getSlug() != null) {
            categoryRepository.findBySlug(request.getSlug())
                    .filter(c -> !c.getId().equals(id))
                    .ifPresent(c -> { throw new DuplicateResourceException("Slug already in use"); });
            category.setSlug(request.getSlug());
        }
        if (request.getParentId() != null) {
            Category parent = findById(request.getParentId());
            category.setParent(parent);
        }

        return toDto(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new ResourceNotFoundException("Category", id);
        }
        categoryRepository.deleteById(id);
    }

    private Category findById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    private CategoryDto.CategoryResponse toDto(Category category) {
        CategoryDto.CategoryResponse dto = modelMapper.map(category, CategoryDto.CategoryResponse.class);
        if (category.getParent() != null) {
            dto.setParentId(category.getParent().getId());
        }
        if (category.getChildren() != null) {
            dto.setChildren(category.getChildren().stream()
                    .map(this::toDto).collect(Collectors.toList()));
        }
        return dto;
    }
}
