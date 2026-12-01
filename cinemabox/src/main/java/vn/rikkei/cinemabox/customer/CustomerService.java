package vn.rikkei.cinemabox.customer;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.rikkei.cinemabox.common.PageResponse;
import vn.rikkei.cinemabox.common.ResourceNotFoundException;

@Service
public class CustomerService {
    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    // Tạo khách hàng mới
    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        if (customerRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException("Email đã được sử dụng: " + request.getEmail());
        }

        Customer customer = new Customer();
        customer.setFullName(request.getFullName().trim());
        customer.setEmail(request.getEmail().trim());
        customer.setPhone(request.getPhone());
        customer.setMemberLevel(request.getMemberLevel() == null
                        ? "STANDARD"
                        : request.getMemberLevel()
        );

        Customer savedCustomer = customerRepository.save(customer);

        return CustomerResponse.from(savedCustomer);
    }

    // Tìm khách hàng theo ID
    @Transactional(readOnly = true)
    public CustomerResponse getById(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy khách hàng có id: " + id
                ));

        return CustomerResponse.from(customer);
    }

    // Danh sách khách hàng có phân trang
    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> getAll(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("Page không được âm");
        }

        if (size < 1 || size > 50) {
            throw new IllegalArgumentException("Size phải nằm trong khoảng từ 1 đến 50");
        }

        Page<Customer> customerPage = customerRepository.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"))
        );

        List<CustomerResponse> content = customerPage.getContent()
                .stream()
                .map(CustomerResponse::from)
                .toList();

        return new PageResponse<>(
                content,
                customerPage.getNumber(),
                customerPage.getSize(),
                customerPage.getTotalElements(),
                customerPage.getTotalPages()
        );
    }
}
