
CREATE TABLE applications (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    image VARCHAR(255) NOT NULL,
    cpu VARCHAR(20) NOT NULL,
    memory VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL
);
