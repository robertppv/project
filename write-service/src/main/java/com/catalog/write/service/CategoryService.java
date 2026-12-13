package com.catalog.write.service;

import com.catalog.write.domain.Category;
import com.catalog.write.domain.ProductDraft;
import com.catalog.write.dto.CategoryDto;
import com.catalog.write.repository.CategoryRepository;
import com.catalog.write.repository.ProductDraftRepository;
import com.catalog.write.repository.ProductRepository;
import com.catalog.write.repository.PropertyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final PropertyRepository propertyRepository;
    private final ProductRepository productRepository;
    private final ProductDraftRepository draftRepository;

    public CategoryService(CategoryRepository categoryRepository, PropertyRepository propertyRepository,
                           ProductRepository productRepository, ProductDraftRepository draftRepository) {
        this.categoryRepository = categoryRepository;
        this.propertyRepository = propertyRepository;
        this.productRepository = productRepository;
        this.draftRepository = draftRepository;
    }

    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    public Category findById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found: " + id));
    }

    @Transactional
    public Category create(CategoryDto dto) {
        String name = dto.getName().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A category with this name already exists");
        }
        Category category = new Category(name, dto.getDescription());
        if (dto.getPropertyIds() != null) {
            requireKnownProperties(dto.getPropertyIds());
            category.setPropertyIds(dto.getPropertyIds());
        }
        return categoryRepository.save(category);
    }

    @Transactional
    public Category update(Long id, CategoryDto dto) {
        Category category = findById(id);
        String name = dto.getName().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A category with this name already exists");
        }
        category.setName(name);
        category.setDescription(dto.getDescription());
        if (dto.getPropertyIds() != null) {
            requireKnownProperties(dto.getPropertyIds());
            category.setPropertyIds(dto.getPropertyIds());
        }
        return categoryRepository.save(category);
    }

    /** A category that products or pending drafts still use cannot be deleted. */
    @Transactional
    public void delete(Long id) {
        if (!categoryRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found: " + id);
        }
        long products = productRepository.countByCategoryId(id);
        long drafts = draftRepository.countByCategoryIdAndStatus(id, ProductDraft.Status.PENDING_APPROVAL);
        if (products > 0 || drafts > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The category is still used by " + products + " product(s) and " + drafts
                            + " pending draft(s). Move or remove them first.");
        }
        categoryRepository.deleteById(id);
    }

    private void requireKnownProperties(Set<Long> ids) {
        if (propertyRepository.findAllById(ids).size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown property id in the list");
        }
    }
}
